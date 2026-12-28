package com.koda.kodaticket.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingExtensionRequest(
        @NotNull(message = "Jumlah menit tambahan wajib diisi")
        @Min(value = 1, message = "Minimal 1 menit")
        Integer additionalMinutes,

        @Size(max = 255, message = "Alasan maksimal 255 karakter")
        String reason
) {
}
