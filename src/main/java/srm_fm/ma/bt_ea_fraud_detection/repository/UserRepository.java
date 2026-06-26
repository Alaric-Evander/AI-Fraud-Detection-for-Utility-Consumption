package srm_fm.ma.bt_ea_fraud_detection.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import srm_fm.ma.bt_ea_fraud_detection.entities.User;
import java.util.Optional;


public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}