package com.winwin.auth.service;

import com.winwin.auth.client.TransformClient;
import com.winwin.auth.dto.TransformResponse;
import com.winwin.auth.entity.ProcessingLog;
import com.winwin.auth.repository.ProcessingLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProcessService {
    private final TransformClient client;
    private final ProcessingLogRepository logs;

    public TransformResponse process(UUID userId, String text) {
        TransformResponse response = client.transform(text);
        logs.save(new ProcessingLog(userId, text, response.getResult()));
        return response;
    }
}
