package edu.ysu.officeque.repository;

import java.time.DayOfWeek;
import java.util.List;
import edu.ysu.officeque.domain.OfficeHour;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeHourRepository extends JpaRepository<OfficeHour, Long> {
    List<OfficeHour> findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(Long facultyId);
    List<OfficeHour> findByFacultyIdAndDayOfWeekOrderByStartTimeAsc(Long facultyId, DayOfWeek day);
}
