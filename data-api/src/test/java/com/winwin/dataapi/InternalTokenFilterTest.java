package com.winwin.dataapi;

import java.util.UUID;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class InternalTokenFilterTest {
    @Test
    void rejectsDuplicateHeadersWithoutReadingTheBodyOrInvokingTheChain() throws Exception {
        var token = UUID.randomUUID().toString();
        var request = spy(new MockHttpServletRequest("POST", "/api/transform"));
        request.addHeader("X-Internal-Token", token);
        request.addHeader("X-Internal-Token", token);
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        new InternalTokenFilter(token).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        verify(request, never()).getInputStream();
        verify(request, never()).getReader();
        verifyNoInteractions(chain);
    }
}
