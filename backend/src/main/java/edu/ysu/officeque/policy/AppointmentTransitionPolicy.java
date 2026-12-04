package edu.ysu.officeque.policy;

import edu.ysu.officeque.domain.ActorRole;
import edu.ysu.officeque.domain.AppointmentStatus;

/**
 * Appointment life cycle: PENDING -> CONFIRMED | REJECTED (faculty); CONFIRMED -> COMPLETED (faculty);
 * PENDING | CONFIRMED -> CANCELLED (student or faculty). Closed states never change.
 */
public class AppointmentTransitionPolicy {
    public AppointmentStatus change(AppointmentStatus current, AppointmentStatus next, ActorRole actor) {
        if (current == null || next == null) {
            throw new IllegalArgumentException("Appointment status is required");
        }
        boolean open = current == AppointmentStatus.PENDING || current == AppointmentStatus.CONFIRMED;
        boolean allowed = switch (actor) {
            case STUDENT -> open && next == AppointmentStatus.CANCELLED;
            case FACULTY -> (current == AppointmentStatus.PENDING
                    && (next == AppointmentStatus.CONFIRMED || next == AppointmentStatus.REJECTED))
                    || (current == AppointmentStatus.CONFIRMED && next == AppointmentStatus.COMPLETED)
                    || (open && next == AppointmentStatus.CANCELLED);
        };
        if (!allowed) {
            throw new IllegalArgumentException("This appointment cannot be changed from "
                    + current.name().toLowerCase() + " to " + next.name().toLowerCase());
        }
        return next;
    }
}
