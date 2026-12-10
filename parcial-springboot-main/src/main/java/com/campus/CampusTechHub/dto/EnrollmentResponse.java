package com.campus.CampusTechHub.dto;

import com.campus.CampusTechHub.entity.WorkShopStatus;
import java.time.Instant;

public record EnrollmentResponse(
        Long id,
        Long workshopId,
        String workshopTitle,
        Instant enrolledAt,
        Instant cancelledAt,
        WorkShopStatus workshopStatus,
        Instant scheduledAt
) {
}
