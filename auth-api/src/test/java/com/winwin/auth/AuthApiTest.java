package com.winwin.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.crypto.bcrypt.BCrypt.checkpw;
import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "data-api.read-timeout=500ms",
        "logging.level.root=OFF",
        "spring.main.banner-mode=off"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE, printOnlyOnFailure = false)
class AuthApiTest {
    private static final String SIGNING_KEY = UUID.randomUUID() + "ї";
    private static final String INTERNAL = UUID.randomUUID().toString();
    private static final String EMAIL = "alex@example.org";
    private static final String REGISTER = "/api/auth/register";
    private static final String LOGIN = "/api/auth/login";
    private static final String PROCESS = "/api/process";
    private static final String TRANSFORM = "/api/transform";
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";
    private static final HttpServer stub = startStub();
    private final AtomicInteger calls = new AtomicInteger();
    private final String password = UUID.randomUUID().toString().substring(0, 4);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        registry.add("JWT_SECRET", () -> SIGNING_KEY);
        registry.add("INTERNAL_TOKEN", () -> INTERNAL);
        registry.add("DATA_API_URL", () -> "http://127.0.0.1:" + stub.getAddress().getPort());
    }

    private static HttpServer startStub() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
            server.start();
            return server;
        } catch (IOException failure) {
            throw new IllegalStateException(failure);
        }
    }

    @AfterAll
    static void stopStub() {
        stub.stop(0);
    }

    @BeforeEach
    void reset() {
        db.update("delete from processing_log");
        db.update("delete from users");
        stub.createContext("/", this::transform);
    }

    @AfterEach
    void removeHandler() {
        stub.removeContext("/");
    }

    private void transform(HttpExchange exchange) throws IOException {
        calls.incrementAndGet();
        try (exchange) {
            var headers = exchange.getRequestHeaders();
            var body = json.readTree(exchange.getRequestBody());
            if (!exchange.getRequestMethod().equals("POST")
                    || !exchange.getRequestURI().toString().equals(TRANSFORM)
                    || !List.of(INTERNAL).equals(headers.get(INTERNAL_TOKEN_HEADER))
                    || headers.containsKey("Authorization")
                    || !headers.getFirst("Content-Type").startsWith("application/json")
                    || body.size() != 1 || !body.path("text").isTextual()) {
                exchange.sendResponseHeaders(400, -1);
                return;
            }
            var text = body.get("text").textValue();
            String reply = switch (text) {
                case "hello" -> "{\"result\":\"HELLO\"}";
                case "" -> "{\"result\":\"\"}";
                case "from-b" -> "{\"result\":\"provided by B\"}";
                case "malformed" -> "{";
                case "number" -> "{\"result\":7}";
                case "missing" -> "{}";
                case "null-result" -> "{\"result\":null}";
                case "empty-body" -> "";
                case "slow" -> {
                    try {
                        Thread.sleep(1500);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                    yield "{\"result\":\"too late\"}";
                }
                default -> "{\"result\":\"private upstream detail\"}";
            };
            int code = switch (text) {
                case "created" -> 201;
                case "forbidden" -> 403;
                case "unavailable" -> 503;
                case "redirect" -> 302;
                default -> 200;
            };
            byte[] bytes = reply.getBytes(UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private ResultActions process(String token, String body) throws Exception {
        return mvc.perform(post(PROCESS).header("Authorization", "Bearer " + token)
                .contentType(APPLICATION_JSON).content(body));
    }

    @Test
    void deniesMissingInvalidForgedAndExpiredTokensWithoutCallingServiceB() throws Exception {
        String body = "{\"text\":\"hello\"}";
        mvc.perform(post(PROCESS).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        process("malformed", body).andExpect(status().isUnauthorized());
        var valid = SignedJWT.parse(login());
        var forged = new SignedJWT(valid.getHeader(), valid.getJWTClaimsSet());
        forged.sign(new MACSigner(UUID.randomUUID().toString().getBytes(UTF_8)));
        process(forged.serialize(), body).andExpect(status().isUnauthorized());
        for (Date expiration : new Date[]{Date.from(Instant.now().minusSeconds(1)), null}) {
            var claims = new JWTClaimsSet.Builder().subject(valid.getJWTClaimsSet().getSubject())
                    .expirationTime(expiration).build();
            var invalid = new SignedJWT(valid.getHeader(), claims);
            invalid.sign(new MACSigner(SIGNING_KEY.getBytes(UTF_8)));
            process(invalid.serialize(), body).andExpect(status().isUnauthorized());
        }
        assertThat(calls.get()).isZero();
    }

    @Test
    void forwardsOnlyTextAndLogsEachSuccessfulResponseForTheAuthenticatedUser() throws Exception {
        String token = login();
        process(token, "{\"text\":\"hello\"}").andExpect(status().isOk())
                .andExpect(content().json("{\"result\":\"HELLO\"}", STRICT));
        process(token, "{\"text\":\"\"}").andExpect(status().isOk())
                .andExpect(content().json("{\"result\":\"\"}", STRICT));
        process(token, "{\"text\":\"from-b\"}").andExpect(status().isOk())
                .andExpect(content().json("{\"result\":\"provided by B\"}", STRICT));
        assertThat(calls.get()).isEqualTo(3);
        assertThat(db.queryForList("""
                select input_text || '=' || output_text from processing_log l join users u on l.user_id=u.id
                where u.email=? and l.created_at is not null and l.id is not null
                """, String.class, EMAIL)).containsExactlyInAnyOrder("hello=HELLO", "=", "from-b=provided by B");
    }

    @Test
    void rejectsPostgresNullCharacterBeforeCallingServiceB() throws Exception {
        String input = json.writeValueAsString(Map.of("text", "before\0after"));
        process(login(), input).andExpect(status().isBadRequest());
        assertThat(calls.get()).isZero();
        assertThat(db.queryForObject("select count(*) from processing_log", Integer.class)).isZero();
    }

    @Test
    void attributesEachProcessingLogToTheUserFromItsBearerToken() throws Exception {
        String firstToken = login();
        String otherEmail = "taylor@example.org";
        String otherToken = login(otherEmail);
        process(otherToken, "{\"text\":\"from-b\"}").andExpect(status().isOk());
        process(firstToken, "{\"text\":\"hello\"}").andExpect(status().isOk());
        assertThat(db.queryForList("""
                select u.email || '=' || l.input_text from processing_log l join users u on u.id=l.user_id
                """, String.class)).containsExactlyInAnyOrder(EMAIL + "=hello", otherEmail + "=from-b");
    }

    @Test
    void rejectsInvalidTextWithoutCallingServiceB() throws Exception {
        String token = login();
        for (String body : List.of("{}", "{", "null", "{\"text\":null}", "{\"text\":1}",
                "{\"text\":true}", "{\"text\":[]}", "{\"text\":{}}")) {
            process(token, body).andExpect(status().isBadRequest());
        }
        assertThat(calls.get()).isZero();
        assertThat(db.queryForObject("select count(*) from processing_log", Integer.class)).isZero();
    }

    @Test
    void hidesUpstreamFailuresAndNeverPersistsThem() throws Exception {
        String token = login();
        var failures = List.of("created", "forbidden", "unavailable", "redirect", "malformed", "number", "missing",
                "null-result", "empty-body", "slow");
        for (String text : failures) {
            process(token, json.writeValueAsString(Map.of("text", text)))
                    .andExpect(status().isBadGateway()).andExpect(content().string(""));
        }
        assertThat(calls.get()).isEqualTo(failures.size());
        assertThat(db.queryForObject("select count(*) from processing_log", Integer.class)).isZero();
    }

    private ResultActions credentials(String path, String email, Object value) throws Exception {
        return mvc.perform(post(path).contentType(APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("email", email, "password", value))));
    }

    private String login() throws Exception {
        return login(EMAIL);
    }

    private String login(String email) throws Exception {
        credentials(REGISTER, email, password).andExpect(status().isCreated());
        var response = credentials(LOGIN, email, password).andExpect(status().isOk())
                .andReturn().getResponse();
        var body = json.readTree(response.getContentAsByteArray());
        assertThat(body.size()).isOne();
        assertThat(body.path("token").isTextual()).isTrue();
        return body.get("token").textValue();
    }

    @Test
    void flywayRecordsTheInitialSchemaMigration() {
        Integer applied = db.queryForObject("""
                SELECT COUNT(*) FROM "flyway_schema_history"
                WHERE "version" = '1' AND "type" = 'SQL' AND "success"
                """, Integer.class);
        assertThat(applied).isOne();
    }

    @Test
    void hashesShortPasswordAndIssuesSignedExpiringJwtForStoredUser() throws Exception {
        var jwt = SignedJWT.parse(login());
        var hash = db.queryForObject("select password_hash from users where email=?", String.class, EMAIL);
        assertThat(checkpw(password, hash)).isTrue();
        assertThat(jwt.verify(new MACVerifier(SIGNING_KEY.getBytes(UTF_8)))).isTrue();
        var claims = jwt.getJWTClaimsSet();
        assertThat(claims.getExpirationTime().toInstant()).isAfter(Instant.now());
        assertThat(UUID.fromString(claims.getSubject()))
                .isEqualTo(db.queryForObject("select id from users", UUID.class));
    }

    @Test
    void duplicateCannotReplaceAccountAndBadCredentialsGet401() throws Exception {
        credentials(LOGIN, EMAIL, password).andExpect(status().isUnauthorized());
        credentials(REGISTER, EMAIL, password).andExpect(status().isCreated());
        credentials(REGISTER, EMAIL.toUpperCase(java.util.Locale.ROOT), password + "x")
                .andExpect(status().isConflict());
        credentials(LOGIN, EMAIL, password + "x").andExpect(status().isUnauthorized());
        credentials(LOGIN, EMAIL, password).andExpect(status().isOk());
        assertThat(db.queryForObject("select count(*) from users", Integer.class)).isOne();
    }

    @Test
    void appliesBcryptLimitInUtf8BytesWithoutTruncatingLoginPasswords() throws Exception {
        String boundary = "ї".repeat(36);
        credentials(REGISTER, EMAIL, boundary).andExpect(status().isCreated());
        credentials(LOGIN, EMAIL, boundary).andExpect(status().isOk());
        credentials(LOGIN, EMAIL, boundary + "x").andExpect(status().isUnauthorized());
        credentials(REGISTER, "other@example.org", boundary + "x").andExpect(status().isBadRequest());
        credentials(LOGIN, "invalid", boundary + "x").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidCredentialsBeforePersisting() throws Exception {
        credentials(REGISTER, "invalid", password).andExpect(status().isBadRequest());
        credentials(REGISTER, EMAIL, " ").andExpect(status().isBadRequest());
        credentials(REGISTER, EMAIL, 1234).andExpect(status().isBadRequest());
        credentials(REGISTER, EMAIL, "ї".repeat(37)).andExpect(status().isBadRequest());
        mvc.perform(post(REGISTER).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        assertThat(db.queryForObject("select count(*) from users", Integer.class)).isZero();
    }
}
