package cn.ppsnav.content.repository;

import cn.ppsnav.content.model.entity.SolarTerm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SolarTermRepository extends JpaRepository<SolarTerm, Long> {

    @Query("SELECT s FROM SolarTerm s WHERE s.status = 1 AND s.startTime <= :now AND s.endTime >= :now ORDER BY s.termNo ASC")
    Optional<SolarTerm> findCurrentTerm(LocalDateTime now);

    Optional<SolarTerm> findFirstByTermNameAndStatus(String termName, Integer status);
}
