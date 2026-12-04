package edu.ysu.officeque.repository;

import java.util.List;
import edu.ysu.officeque.domain.MeetingRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeetingRecordRepository extends JpaRepository<MeetingRecord, Long> {
    List<MeetingRecord> findByStudentIdOrderByEndedAtDesc(Long studentId);
    List<MeetingRecord> findByFacultyIdOrderByEndedAtDesc(Long facultyId);
}
