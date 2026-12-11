package com.winwin.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "users")
class User {
    @Id @GeneratedValue
    private UUID id;
    private String email;
    @Column(name = "password_hash")
    private String passwordHash;

    protected User() {}

    User(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    UUID id() {
        return id;
    }

    String passwordHash() {
        return passwordHash;
    }
}
