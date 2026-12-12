package com.winwin.dataapi.controller;

import com.winwin.dataapi.dto.TransformRequest;
import com.winwin.dataapi.dto.TransformResponse;
import com.winwin.dataapi.service.TransformService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class TransformController {
    private static final String TRANSFORM_PATH = "/api/transform";

    private final TransformService service;

    @PostMapping(TRANSFORM_PATH)
    TransformResponse transform(@Valid @RequestBody TransformRequest request) {
        return new TransformResponse(service.uppercase(request.getText()));
    }
}
