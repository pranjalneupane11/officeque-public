package edu.ysu.officeque.repository;

import java.util.List;
import edu.ysu.officeque.domain.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findAllByOrderByPinnedDescCreatedAtDesc();
    List<Announcement> findByFacultyIdOrderByPinnedDescCreatedAtDesc(Long facultyId);
}
