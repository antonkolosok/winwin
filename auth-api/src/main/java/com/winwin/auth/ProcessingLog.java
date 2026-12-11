package com.winwin.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processing_log")
class ProcessingLog {
    @Id @GeneratedValue
    private UUID id;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "input_text")
    private String inputText;
    @Column(name = "output_text")
    private String outputText;
    @Column(name = "created_at")
    private Instant createdAt;

    protected ProcessingLog() {}

    ProcessingLog(UUID userId, String inputText, String outputText) {
        this.userId = userId;
        this.inputText = inputText;
        this.outputText = outputText;
        this.createdAt = Instant.now();
    }
}
