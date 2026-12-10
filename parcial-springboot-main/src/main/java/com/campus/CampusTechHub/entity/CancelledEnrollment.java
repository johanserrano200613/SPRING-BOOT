package com.campus.CampusTechHub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

@Entity
public class CancelledEnrollment {
    @Id
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "workshop_id", nullable = false)
    private WorkShop workshop;

    @Column(nullable = false)
    private Instant enrolledAt;

    @Column(nullable = false)
    private Instant cancelledAt;

    protected CancelledEnrollment() {}

    public CancelledEnrollment(Enrollment enrollment, Instant cancelledAt) {
        this.id = enrollment.getId();
        this.user = enrollment.getUser();
        this.workshop = enrollment.getWorkshop();
        this.enrolledAt = enrollment.getEnrolledAt();
        this.cancelledAt = cancelledAt;
    }

    public Long getId() { return id; }
    public WorkShop getWorkshop() { return workshop; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public Instant getCancelledAt() { return cancelledAt; }
}
