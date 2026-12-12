package com.winwin.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "processing_log")
public class ProcessingLog {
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

    public ProcessingLog(UUID userId, String inputText, String outputText) {
        this.userId = userId;
        this.inputText = inputText;
        this.outputText = outputText;
        this.createdAt = Instant.now();
    }
}
