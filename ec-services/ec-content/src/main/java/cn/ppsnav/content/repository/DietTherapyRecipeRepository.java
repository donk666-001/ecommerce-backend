package cn.ppsnav.content.repository;

import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DietTherapyRecipeRepository extends JpaRepository<DietTherapyRecipe, Long> {

    List<DietTherapyRecipe> findBySolarTermIdOrderByIdAsc(Long solarTermId);
}
