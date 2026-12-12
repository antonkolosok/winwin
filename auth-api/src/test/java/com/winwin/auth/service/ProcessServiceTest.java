package com.winwin.auth.service;

import com.winwin.auth.client.TransformClient;
import com.winwin.auth.dto.TransformResponse;
import com.winwin.auth.entity.ProcessingLog;
import com.winwin.auth.repository.ProcessingLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessServiceTest {
    @Mock TransformClient client;
    @Mock ProcessingLogRepository logs;
    @InjectMocks ProcessService service;

    @Test
    void logsTheUpstreamResultForTheAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        var response = new TransformResponse("upstream result");
        when(client.transform("hello")).thenReturn(response);

        assertThat(service.process(userId, "hello")).isSameAs(response);

        var entry = ArgumentCaptor.forClass(ProcessingLog.class);
        verify(logs).save(entry.capture());
        assertThat(entry.getValue().getUserId()).isEqualTo(userId);
        assertThat(entry.getValue().getInputText()).isEqualTo("hello");
        assertThat(entry.getValue().getOutputText()).isEqualTo("upstream result");
        assertThat(entry.getValue().getCreatedAt()).isNotNull();
    }

    @Test
    void upstreamFailureDoesNotCreateALog() {
        when(client.transform("hello")).thenThrow(new RestClientException("unavailable"));
        assertThatThrownBy(() -> service.process(UUID.randomUUID(), "hello"))
                .isInstanceOf(RestClientException.class);
        verifyNoInteractions(logs);
    }
}
