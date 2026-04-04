package shukangbao.ai.database;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    List<Member> findByAccountId(Long accountId);

    Optional<Member> findByIdAndAccountId(Long id, Long accountId);
}
