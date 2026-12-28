package com.koda.kodaticket.repository;

import com.koda.kodaticket.entity.BookingExtension;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookingExtensionRepository extends JpaRepository<BookingExtension, Long> {

    boolean existsByBookingId(Long bookingId);

    Optional<BookingExtension> findByBookingId(Long bookingId);
}
