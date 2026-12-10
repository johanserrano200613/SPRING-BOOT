package com.campus.CampusTechHub.dto;

import jakarta.validation.constraints.*;

public record RatingRequest() {

    @Size(max = 200, message = "El cometario no puede superar los 200 caracteres")
    String comment,

    @NotNull @Min(1) @Max(5)
    Integer score,
}
