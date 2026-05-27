package cn.ppsnav.content.repository;

import cn.ppsnav.content.model.entity.SleepRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SleepRecordRepository extends JpaRepository<SleepRecord, Long> {

    Optional<SleepRecord> findByUserIdAndRecordDate(Long userId, LocalDate recordDate);

    List<SleepRecord> findByUserIdAndRecordDateBetweenOrderByRecordDateAsc(Long userId, LocalDate startDate, LocalDate endDate);
}
