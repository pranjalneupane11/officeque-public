package edu.ysu.officeque.repository;

import java.util.Collection;
import java.util.List;
import edu.ysu.officeque.domain.QueueEntry;
import edu.ysu.officeque.domain.QueueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QueueEntryRepository extends JpaRepository<QueueEntry, Long> {
    boolean existsBySessionIdAndStudentIdAndStatusIn(Long sessionId, Long studentId, Collection<QueueStatus> statuses);
    List<QueueEntry> findBySessionIdOrderByIdAsc(Long sessionId);
    List<QueueEntry> findBySessionIdAndStatusOrderByIdAsc(Long sessionId, QueueStatus status);
    List<QueueEntry> findByStudentIdAndStatusInOrderByIdDesc(Long studentId, Collection<QueueStatus> statuses);
    List<QueueEntry> findByFacultyIdOrderByIdDesc(Long facultyId);
    long countBySessionIdAndStatus(Long sessionId, QueueStatus status);
}
