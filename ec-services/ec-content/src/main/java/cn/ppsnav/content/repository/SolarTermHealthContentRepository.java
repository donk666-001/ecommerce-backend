package cn.ppsnav.content.repository;

import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolarTermHealthContentRepository extends JpaRepository<SolarTermHealthContent, Long> {

    List<SolarTermHealthContent> findBySolarTermIdOrderByContentTypeAscSortOrderAsc(Long solarTermId);
}
