package edu.ysu.officeque.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import edu.ysu.officeque.domain.Appointment;
import edu.ysu.officeque.domain.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByFacultyIdAndStatusIn(Long facultyId, Collection<AppointmentStatus> statuses);
    List<Appointment> findByFacultyIdAndStatusInAndStartTimeBetween(Long facultyId, Collection<AppointmentStatus> statuses,
                                                                   LocalDateTime from, LocalDateTime to);
    List<Appointment> findByStudentIdAndStatusIn(Long studentId, Collection<AppointmentStatus> statuses);
    List<Appointment> findByStudentIdOrderByStartTimeDesc(Long studentId);
    List<Appointment> findByFacultyIdOrderByStartTimeDesc(Long facultyId);
    long countByFacultyIdAndStatus(Long facultyId, AppointmentStatus status);
}
