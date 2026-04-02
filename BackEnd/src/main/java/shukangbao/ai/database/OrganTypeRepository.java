package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganTypeRepository extends JpaRepository<OrganType, Long> {

    Optional<OrganType> findByMemberAndTypeName(Member member, String typeName);
}
