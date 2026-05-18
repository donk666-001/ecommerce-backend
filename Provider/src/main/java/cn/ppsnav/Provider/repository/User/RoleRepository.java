package cn.ppsnav.Provider.repository.User;

import cn.ppsnav.Provider.model.entity.Role;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<@NotNull Role, @NotNull Long> {
    
    Optional<Role> findByCode(String code);
    
    boolean existsByCode(String code);
}
