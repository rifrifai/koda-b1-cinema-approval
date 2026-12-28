package com.koda.kodaticket.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "booking.extension")
public record BookingExtensionProperties(int maxMinutes) {
}
