package edu.ysu.officeque.unit;

import static org.junit.jupiter.api.Assertions.*;

import edu.ysu.officeque.domain.ActorRole;
import edu.ysu.officeque.domain.AppointmentStatus;
import edu.ysu.officeque.policy.AppointmentTransitionPolicy;
import org.junit.jupiter.api.Test;

class AppointmentTransitionPolicyTest {
    private final AppointmentTransitionPolicy policy = new AppointmentTransitionPolicy();

    @Test
    void facultyConfirmsOrRejectsPending() {
        assertEquals(AppointmentStatus.CONFIRMED, policy.change(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, ActorRole.FACULTY));
        assertEquals(AppointmentStatus.REJECTED, policy.change(AppointmentStatus.PENDING, AppointmentStatus.REJECTED, ActorRole.FACULTY));
    }

    @Test
    void studentMayCancelPendingOrConfirmedOnly() {
        assertEquals(AppointmentStatus.CANCELLED, policy.change(AppointmentStatus.CONFIRMED, AppointmentStatus.CANCELLED, ActorRole.STUDENT));
        assertThrows(IllegalArgumentException.class, () -> policy.change(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, ActorRole.STUDENT));
    }

    @Test
    void onlyConfirmedAppointmentsCanBeCompleted() {
        assertEquals(AppointmentStatus.COMPLETED, policy.change(AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED, ActorRole.FACULTY));
        assertThrows(IllegalArgumentException.class, () -> policy.change(AppointmentStatus.PENDING, AppointmentStatus.COMPLETED, ActorRole.FACULTY));
    }

    @Test
    void closedAppointmentsNeverChange() {
        assertThrows(IllegalArgumentException.class, () -> policy.change(AppointmentStatus.CANCELLED, AppointmentStatus.CONFIRMED, ActorRole.FACULTY));
        assertThrows(IllegalArgumentException.class, () -> policy.change(AppointmentStatus.REJECTED, AppointmentStatus.CANCELLED, ActorRole.STUDENT));
    }
}
