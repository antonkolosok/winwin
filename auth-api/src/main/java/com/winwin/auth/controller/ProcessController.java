package com.winwin.auth.controller;

import com.winwin.auth.dto.TextRequest;
import com.winwin.auth.dto.TransformResponse;
import com.winwin.auth.http.DataApiPaths;
import com.winwin.auth.service.ProcessService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ProcessController {
    private final ProcessService processing;

    @PostMapping(DataApiPaths.PROCESS)
    public TransformResponse process(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TextRequest request) {
        return processing.process(UUID.fromString(jwt.getSubject()), request.getText());
    }
}
