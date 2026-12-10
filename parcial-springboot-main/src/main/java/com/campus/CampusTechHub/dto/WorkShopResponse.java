package com.campus.CampusTechHub.dto;

import com.campus.CampusTechHub.entity.WorkShopStatus;

import java.time.Instant;

public record WorkShopResponse(
        Long id,
        String title,
        String description,
        String mentorName,
        String category,
        Instant scheduledAt,
        int maxCapacity,
        long availableSpots,
        WorkShopStatus status
) {
}
