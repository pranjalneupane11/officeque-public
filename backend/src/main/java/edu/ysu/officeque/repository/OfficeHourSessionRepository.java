package edu.ysu.officeque.repository;

import java.util.List;
import java.util.Optional;
import edu.ysu.officeque.domain.OfficeHourSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeHourSessionRepository extends JpaRepository<OfficeHourSession, Long> {
    List<OfficeHourSession> findByFacultyIdOrderByIdDesc(Long facultyId);
    Optional<OfficeHourSession> findFirstByFacultyIdAndActiveTrueOrderByIdDesc(Long facultyId);
}
