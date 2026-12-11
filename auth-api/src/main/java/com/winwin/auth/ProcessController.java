package com.winwin.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class ProcessController {
    // PostgreSQL text columns cannot store U+0000.
    record Input(@NotNull @Pattern(regexp = "[^\\x00]*") String text) {}

    private final DataApiClient client;
    private final ProcessingLogRepository logs;

    ProcessController(DataApiClient client, ProcessingLogRepository logs) {
        this.client = client;
        this.logs = logs;
    }

    @PostMapping("/api/process")
    DataApiClient.Result process(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Input input) {
        var output = client.transform(input.text());
        logs.save(new ProcessingLog(UUID.fromString(jwt.getSubject()), input.text(), output.result()));
        return output;
    }
}
