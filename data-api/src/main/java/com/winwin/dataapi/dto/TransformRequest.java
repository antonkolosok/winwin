package com.winwin.dataapi.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransformRequest {
    @NotNull
    private String text;
}
