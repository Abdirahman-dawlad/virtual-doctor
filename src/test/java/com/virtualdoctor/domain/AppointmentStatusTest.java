package com.virtualdoctor.domain;

import static com.virtualdoctor.domain.enums.AppointmentStatus.CANCELLED;
import static com.virtualdoctor.domain.enums.AppointmentStatus.COMPLETED;
import static com.virtualdoctor.domain.enums.AppointmentStatus.CONFIRMED;
import static com.virtualdoctor.domain.enums.AppointmentStatus.IN_PROGRESS;
import static com.virtualdoctor.domain.enums.AppointmentStatus.REJECTED;
import static com.virtualdoctor.domain.enums.AppointmentStatus.REQUESTED;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AppointmentStatusTest {

    @Test
    void requestedCanBeConfirmedRejectedOrCancelled() {
        assertTrue(REQUESTED.canTransitionTo(CONFIRMED));
        assertTrue(REQUESTED.canTransitionTo(REJECTED));
        assertTrue(REQUESTED.canTransitionTo(CANCELLED));
        assertFalse(REQUESTED.canTransitionTo(COMPLETED));
        assertFalse(REQUESTED.canTransitionTo(IN_PROGRESS));
    }

    @Test
    void confirmedCanStartOrBeCancelled() {
        assertTrue(CONFIRMED.canTransitionTo(IN_PROGRESS));
        assertTrue(CONFIRMED.canTransitionTo(CANCELLED));
        assertFalse(CONFIRMED.canTransitionTo(COMPLETED));
    }

    @Test
    void inProgressCanOnlyBeCompleted() {
        assertTrue(IN_PROGRESS.canTransitionTo(COMPLETED));
        assertFalse(IN_PROGRESS.canTransitionTo(CANCELLED));
    }

    @Test
    void finalStatesCannotChange() {
        for (var next : com.virtualdoctor.domain.enums.AppointmentStatus.values()) {
            assertFalse(COMPLETED.canTransitionTo(next));
            assertFalse(CANCELLED.canTransitionTo(next));
            assertFalse(REJECTED.canTransitionTo(next));
        }
    }

    @Test
    void cancelledAndRejectedFreeTheSlot() {
        assertFalse(CANCELLED.blocksSlot());
        assertFalse(REJECTED.blocksSlot());
        assertTrue(REQUESTED.blocksSlot());
        assertTrue(CONFIRMED.blocksSlot());
        assertTrue(COMPLETED.blocksSlot());
    }
}
