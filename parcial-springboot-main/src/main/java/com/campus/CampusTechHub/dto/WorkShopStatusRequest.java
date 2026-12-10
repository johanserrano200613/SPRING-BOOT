package com.campus.CampusTechHub.dto;

import com.campus.CampusTechHub.entity.WorkShopStatus;
import jakarta.validation.constraints.NotNull;

public record WorkShopStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        WorkShopStatus status
) {
}
