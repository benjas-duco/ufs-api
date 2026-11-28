package cl.lowcost.ufs.users.Repos;

import cl.lowcost.ufs.users.Models.Roles;
import cl.lowcost.ufs.users.Models.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Roles role);
}
