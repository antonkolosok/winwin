package com.winwin.auth.dto;

import com.winwin.auth.validation.NoNullCharacter;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TextRequest {
    @NotNull
    @NoNullCharacter
    private String text;
}
