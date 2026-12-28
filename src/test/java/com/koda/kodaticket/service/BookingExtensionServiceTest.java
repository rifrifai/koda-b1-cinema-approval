package com.koda.kodaticket.service;

import com.koda.kodaticket.config.BookingExtensionProperties;
import com.koda.kodaticket.dto.BookingExtensionRequest;
import com.koda.kodaticket.dto.BookingExtensionResponse;
import com.koda.kodaticket.dto.BookingSummaryResponse;
import com.koda.kodaticket.entity.Booking;
import com.koda.kodaticket.entity.BookingExtension;
import com.koda.kodaticket.entity.BookingStatus;
import com.koda.kodaticket.entity.ExtensionStatus;
import com.koda.kodaticket.exception.BusinessRuleException;
import com.koda.kodaticket.exception.DuplicateResourceException;
import com.koda.kodaticket.exception.InvalidBookingStateException;
import com.koda.kodaticket.exception.ResourceNotFoundException;
import com.koda.kodaticket.repository.BookingExtensionRepository;
import com.koda.kodaticket.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingExtensionServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    private BookingRepository bookingRepository;
    private BookingExtensionRepository extensionRepository;
    private BookingExtensionService service;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        extensionRepository = mock(BookingExtensionRepository.class);
        service = new BookingExtensionService(bookingRepository, extensionRepository,
                new BookingExtensionProperties(30), CLOCK);

        when(extensionRepository.saveAndFlush(any(BookingExtension.class))).thenAnswer(invocation -> {
            BookingExtension extension = invocation.getArgument(0);
            ReflectionTestUtils.setField(extension, "id", 5L);
            return extension;
        });
        when(bookingRepository.getReferenceById(42L))
                .thenReturn(new Booking(null, null, NOW, NOW.plusMinutes(10), BigDecimal.TEN));
    }

    private void givenBooking(BookingStatus status, LocalDateTime expiresAt) {
        when(bookingRepository.findSummaryById(42L)).thenReturn(Optional.of(new BookingSummaryResponse(
                42L, status, 7L, "Film", "Cinema", "Studio 1", NOW.plusDays(1), new BigDecimal("100000"),
                NOW.minusMinutes(5), expiresAt, "customer.a")));
    }

    @Test
    void storesPendingRequestWithoutChangingBookingExpiryOrSeats() {
        LocalDateTime expiresAt = NOW.plusMinutes(10);
        givenBooking(BookingStatus.PENDING_PAYMENT, expiresAt);

        BookingExtensionResponse response =
                service.request("customer.a", 42L, new BookingExtensionRequest(15, "Macet di jalan"));

        assertThat(response.status()).isEqualTo(ExtensionStatus.PENDING);
        assertThat(response.bookingId()).isEqualTo(42L);
        assertThat(response.additionalMinutes()).isEqualTo(15);
        assertThat(response.bookingExpiresAt()).isEqualTo(expiresAt); // batas waktu booking tidak berubah

        ArgumentCaptor<BookingExtension> captor = ArgumentCaptor.forClass(BookingExtension.class);
        verify(extensionRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ExtensionStatus.PENDING);

        // Booking hanya dibaca: tidak ada perubahan status/expiry booking
        verify(bookingRepository, never()).transition(any(), any(), any());
        verify(bookingRepository, never()).transitionIfNotExpired(any(), any(), any(), any());
        verify(bookingRepository, never()).expireOverdue(any());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsSecondRequestForSameBookingWith409Exception() {
        givenBooking(BookingStatus.PENDING_PAYMENT, NOW.plusMinutes(10));
        when(extensionRepository.existsByBookingId(42L)).thenReturn(true);

        assertThatThrownBy(() -> service.request("customer.a", 42L, new BookingExtensionRequest(10, null)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(extensionRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsRequestFromNonOwner() {
        givenBooking(BookingStatus.PENDING_PAYMENT, NOW.plusMinutes(10));

        assertThatThrownBy(() -> service.request("customer.b", 42L, new BookingExtensionRequest(10, null)))
                .isInstanceOf(AccessDeniedException.class);
        verify(extensionRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsRequestWhenBookingIsNotPendingPayment() {
        givenBooking(BookingStatus.PAID, NOW.plusMinutes(10));

        assertThatThrownBy(() -> service.request("customer.a", 42L, new BookingExtensionRequest(10, null)))
                .isInstanceOf(InvalidBookingStateException.class);
        verify(extensionRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsRequestWhenBookingValidityHasPassed() {
        givenBooking(BookingStatus.PENDING_PAYMENT, NOW.minusMinutes(1));

        assertThatThrownBy(() -> service.request("customer.a", 42L, new BookingExtensionRequest(10, null)))
                .isInstanceOf(InvalidBookingStateException.class);
        verify(extensionRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsRequestAboveConfiguredMaximum() {
        givenBooking(BookingStatus.PENDING_PAYMENT, NOW.plusMinutes(10));

        assertThatThrownBy(() -> service.request("customer.a", 42L, new BookingExtensionRequest(31, null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(extensionRepository, never()).saveAndFlush(any());
    }

    @Test
    void failsWhenBookingDoesNotExist() {
        when(bookingRepository.findSummaryById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.request("customer.a", 99L, new BookingExtensionRequest(10, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
