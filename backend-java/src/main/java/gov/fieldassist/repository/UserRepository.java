package gov.fieldassist.repository;

import gov.fieldassist.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUidAndIsActiveTrue(String uid);
}
