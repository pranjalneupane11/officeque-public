package edu.ysu.officeque.repository;

import java.util.List;
import java.util.Optional;
import edu.ysu.officeque.domain.FacultyProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FacultyProfileRepository extends JpaRepository<FacultyProfile, Long> {
    List<FacultyProfile> findAllByOrderByNameAsc();
    Optional<FacultyProfile> findByUserId(Long userId);

    /**
     * Row lock (SELECT ... FOR UPDATE) on one faculty member. Booking and queue-join transactions for the same
     * professor run one at a time, so two simultaneous requests cannot both pass the conflict / duplicate checks.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FacultyProfile f where f.id = :id")
    Optional<FacultyProfile> lockById(@Param("id") Long id);
}
