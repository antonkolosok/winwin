package com.winwin.dataapi;

import java.util.Locale;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TransformController {
    record Result(String result) {}

    @PostMapping("/api/transform")
    ResponseEntity<Result> transform(@RequestBody JsonNode body) {
        JsonNode text = body.path("text");
        if (!text.isTextual()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(new Result(text.textValue().toUpperCase(Locale.ROOT)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Void> unreadableBody() {
        return ResponseEntity.badRequest().build();
    }
}
