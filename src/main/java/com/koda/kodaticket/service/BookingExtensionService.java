package com.koda.kodaticket.service;

import com.koda.kodaticket.config.BookingExtensionProperties;
import com.koda.kodaticket.dto.BookingExtensionRequest;
import com.koda.kodaticket.dto.BookingExtensionResponse;
import com.koda.kodaticket.dto.BookingSummaryResponse;
import com.koda.kodaticket.entity.Booking;
import com.koda.kodaticket.entity.BookingExtension;
import com.koda.kodaticket.entity.BookingStatus;
import com.koda.kodaticket.exception.BusinessRuleException;
import com.koda.kodaticket.exception.DuplicateResourceException;
import com.koda.kodaticket.exception.InvalidBookingStateException;
import com.koda.kodaticket.exception.ResourceNotFoundException;
import com.koda.kodaticket.repository.BookingExtensionRepository;
import com.koda.kodaticket.repository.BookingRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class BookingExtensionService {

    private final BookingRepository bookingRepository;
    private final BookingExtensionRepository extensionRepository;
    private final BookingExtensionProperties properties;
    private final Clock clock;

    public BookingExtensionService(BookingRepository bookingRepository,
                                   BookingExtensionRepository extensionRepository,
                                   BookingExtensionProperties properties,
                                   Clock clock) {
        this.bookingRepository = bookingRepository;
        this.extensionRepository = extensionRepository;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Menyimpan pengajuan perpanjangan berstatus PENDING. Hanya INSERT ke booking_extensions:
     * expires_at booking dan status kursi tidak disentuh (persetujuan adalah langkah terpisah).
     */
    @Transactional
    public BookingExtensionResponse request(String username, Long bookingId, BookingExtensionRequest request) {
        BookingSummaryResponse booking = getOwnedBooking(username, bookingId);

        if (booking.status() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidBookingStateException("Booking " + bookingId + " berstatus " + booking.status()
                    + ", perpanjangan hanya untuk booking PENDING_PAYMENT");
        }
        if (!booking.expiresAt().isAfter(LocalDateTime.now(clock))) {
            throw new InvalidBookingStateException("Masa berlaku booking " + bookingId + " sudah habis");
        }
        if (request.additionalMinutes() > properties.maxMinutes()) {
            throw new BusinessRuleException("Perpanjangan maksimal " + properties.maxMinutes() + " menit");
        }
        if (extensionRepository.existsByBookingId(bookingId)) {
            throw new DuplicateResourceException("Booking " + bookingId + " sudah memiliki pengajuan perpanjangan");
        }

        Booking bookingRef = bookingRepository.getReferenceById(bookingId);
        // saveAndFlush: pelanggaran unique constraint (request bersamaan) langsung terdeteksi -> 409
        BookingExtension saved = extensionRepository.saveAndFlush(new BookingExtension(
                bookingRef, request.additionalMinutes(), request.reason(), LocalDateTime.now(clock)));
        return BookingExtensionResponse.of(saved, bookingId, booking.expiresAt());
    }

    public BookingExtensionResponse findByBooking(String username, Long bookingId) {
        BookingSummaryResponse booking = getOwnedBooking(username, bookingId);
        BookingExtension extension = extensionRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Booking " + bookingId + " belum memiliki pengajuan perpanjangan"));
        return BookingExtensionResponse.of(extension, bookingId, booking.expiresAt());
    }

    /** Resource ownership validation: hanya pemilik booking yang boleh mengajukan / melihat. */
    private BookingSummaryResponse getOwnedBooking(String username, Long bookingId) {
        BookingSummaryResponse booking = bookingRepository.findSummaryById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking dengan id " + bookingId + " tidak ditemukan"));
        if (!booking.ownerUsername().equalsIgnoreCase(username)) {
            throw new AccessDeniedException("Booking ini bukan milik Anda");
        }
        return booking;
    }
}
