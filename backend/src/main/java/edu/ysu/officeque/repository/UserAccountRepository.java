package edu.ysu.officeque.repository;

import java.util.List;
import java.util.Optional;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<UserAccount> findByRoleOrderByFullNameAsc(Role role);
    List<UserAccount> findByRoleAndActiveTrueOrderByFullNameAsc(Role role);
    List<UserAccount> findAllByOrderByRoleAscFullNameAsc();
    long countByRole(Role role);
}
