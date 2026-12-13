package com.winwin.dataapi.filter;

import java.util.UUID;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class InternalTokenFilterTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void requiresExactlyOneTokenBeforeReadingTheBodyOrInvokingTheChain(int headerCount) throws Exception {
        var token = UUID.randomUUID().toString();
        var request = spy(new MockHttpServletRequest());
        for (int i = 0; i < headerCount; i++) {
            request.addHeader("X-Internal-Token", token);
        }
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        new InternalTokenFilter(token).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        verify(request, never()).getInputStream();
        verify(request, never()).getReader();
        verifyNoInteractions(chain);
    }
}
