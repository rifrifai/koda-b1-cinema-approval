package com.koda.kodaticket.dto;

import com.koda.kodaticket.entity.BookingExtension;
import com.koda.kodaticket.entity.ExtensionStatus;

import java.time.LocalDateTime;

public record BookingExtensionResponse(
        Long id,
        Long bookingId,
        Integer additionalMinutes,
        String reason,
        ExtensionStatus status,
        LocalDateTime createdAt,
        LocalDateTime bookingExpiresAt
) {
    /** bookingExpiresAt adalah batas waktu booking SAAT INI; pengajuan PENDING tidak mengubahnya. */
    public static BookingExtensionResponse of(BookingExtension extension, Long bookingId,
                                              LocalDateTime bookingExpiresAt) {
        return new BookingExtensionResponse(extension.getId(), bookingId, extension.getAdditionalMinutes(),
                extension.getReason(), extension.getStatus(), extension.getCreatedAt(), bookingExpiresAt);
    }
}
