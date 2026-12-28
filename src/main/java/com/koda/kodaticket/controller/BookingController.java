package com.koda.kodaticket.controller;

import com.koda.kodaticket.dto.BookingDetailResponse;
import com.koda.kodaticket.dto.BookingExtensionRequest;
import com.koda.kodaticket.dto.BookingExtensionResponse;
import com.koda.kodaticket.dto.BookingRequest;
import com.koda.kodaticket.dto.BookingSummaryResponse;
import com.koda.kodaticket.dto.PageResponse;
import com.koda.kodaticket.notification.BookingNotificationService;
import com.koda.kodaticket.notification.BookingNotificationStatusResponse;
import com.koda.kodaticket.service.BookingExtensionService;
import com.koda.kodaticket.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint untuk CUSTOMER: seluruh operasi hanya berlaku pada booking milik pemanggil. */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final BookingNotificationService notificationService;
    private final BookingExtensionService extensionService;

    public BookingController(BookingService bookingService, BookingNotificationService notificationService,
                             BookingExtensionService extensionService) {
        this.bookingService = bookingService;
        this.notificationService = notificationService;
        this.extensionService = extensionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDetailResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BookingRequest request) {
        return bookingService.create(jwt.getSubject(), request);
    }

    @GetMapping
    public PageResponse<BookingSummaryResponse> findMine(@AuthenticationPrincipal Jwt jwt,
                                                         @PageableDefault(size = 10) Pageable pageable) {
        return bookingService.findMine(jwt.getSubject(), pageable);
    }

    @GetMapping("/{id}")
    public BookingDetailResponse findById(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return bookingService.findMineById(jwt.getSubject(), id);
    }

    /** Status notifikasi booking (eventId = EVT-{bookingId}). Tidak mengubah status booking maupun kursi. */
    @GetMapping("/{id}/notification-status")
    public BookingNotificationStatusResponse notificationStatus(@AuthenticationPrincipal Jwt jwt,
                                                                @PathVariable Long id) {
        return notificationService.checkStatus(jwt.getSubject(), id);
    }

    /** Mengajukan perpanjangan waktu booking: disimpan PENDING, batas waktu dan kursi tidak berubah. */
    @PostMapping("/{id}/extension-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingExtensionResponse requestExtension(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                     @Valid @RequestBody BookingExtensionRequest request) {
        return extensionService.request(jwt.getSubject(), id, request);
    }

    @GetMapping("/{id}/extension-requests")
    public BookingExtensionResponse getExtension(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return extensionService.findByBooking(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/pay")
    public BookingDetailResponse pay(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return bookingService.pay(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/cancel")
    public BookingDetailResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return bookingService.cancel(jwt.getSubject(), id);
    }
}
