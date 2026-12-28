package com.koda.kodaticket.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/** Pengajuan perpanjangan waktu booking. Satu booking maksimal satu pengajuan. */
@Entity
@Table(name = "booking_extensions",
        uniqueConstraints = @UniqueConstraint(name = "uk_booking_extensions_booking", columnNames = "booking_id"))
public class BookingExtension {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Foreign key ke bookings
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "additional_minutes", nullable = false)
    private Integer additionalMinutes;

    @Column(length = 255)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExtensionStatus status = ExtensionStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected BookingExtension() {
    }

    public BookingExtension(Booking booking, Integer additionalMinutes, String reason, LocalDateTime createdAt) {
        this.booking = booking;
        this.additionalMinutes = additionalMinutes;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public Integer getAdditionalMinutes() { return additionalMinutes; }
    public String getReason() { return reason; }
    public ExtensionStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
