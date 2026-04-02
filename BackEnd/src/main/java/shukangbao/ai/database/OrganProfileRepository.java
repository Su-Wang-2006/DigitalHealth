package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface OrganProfileRepository extends JpaRepository<OrganProfile, Long> {
    Optional<OrganProfile> findByOrganTypeAndOrganName(OrganType organType, String organName);

    List<OrganProfile> findByOrganType(OrganType organType);
}