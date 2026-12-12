package com.winwin.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.winwin.auth.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Locale;

@Getter
public abstract class CredentialsRequest {
    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @Setter
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank
    @MaxUtf8Bytes(72)
    private String password;

    public void setEmail(String email) {
        this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
