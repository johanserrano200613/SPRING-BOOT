package com.campus.CampusTechHub.entity;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkShop {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 250)
    private String description;

    @Column(nullable = false, length = 100)
    private String mentorName;

    @Column(nullable = false, length = 100)
    private String category;

    @NotNull(message = "La fecha y hora del taller son obligatorias")
    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;


    private int maxCapacity;
    @Enumerated(EnumType.STRING)
    private WorkShopStatus status;

    public WorkShop(
            String title,
            String description,
            String mentorName,
            String category,
            Instant scheduledAt,
            int maxCapacity
    ) {
        updateDetails(title, description, mentorName, category, scheduledAt, maxCapacity);
        this.status = WorkShopStatus.PROGRAMADO;
    }

    public void updateDetails(
            String title,
            String description,
            String mentorName,
            String category,
            Instant scheduledAt,
            int maxCapacity
    ) {
        this.title = title;
        this.description = description;
        this.mentorName = mentorName;
        this.category = category;
        this.scheduledAt = scheduledAt;
        this.maxCapacity = maxCapacity;
    }

    public void changeStatus(WorkShopStatus status) {
        this.status = status;
    }
}
