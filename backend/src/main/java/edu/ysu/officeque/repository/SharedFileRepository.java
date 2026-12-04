package edu.ysu.officeque.repository;

import java.util.List;
import edu.ysu.officeque.domain.FileScope;
import edu.ysu.officeque.domain.SharedFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SharedFileRepository extends JpaRepository<SharedFile, Long> {
    List<SharedFile> findByScopeOrderByUploadedAtDesc(FileScope scope);
    List<SharedFile> findByFacultyIdAndScopeOrderByUploadedAtDesc(Long facultyId, FileScope scope);
}
