package com.server.TIMS.library.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LibraryReservationTest {
    @Test
    void returnedCopyCanMakeReservationReady() {
        LibraryReservation reservation = new LibraryReservation(UUID.randomUUID(), UUID.randomUUID(),
            Instant.now().plusSeconds(604800));
        UUID copyId = UUID.randomUUID();

        reservation.markReady(copyId);

        assertThat(reservation.getStatus()).isEqualTo(LibraryReservationStatus.READY);
        assertThat(reservation.getCopyId()).isEqualTo(copyId);
        assertThat(reservation.getReadyAt()).isNotNull();
    }

    @Test
    void reservationCannotBeFulfilledAfterCancellation() {
        LibraryReservation reservation = new LibraryReservation(UUID.randomUUID(), UUID.randomUUID(),
            Instant.now().plusSeconds(604800));
        reservation.cancel();

        assertThat(reservation.getStatus()).isEqualTo(LibraryReservationStatus.CANCELLED);
    }
}
