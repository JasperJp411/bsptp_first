package com.bsptp.server.repository;

import com.bsptp.server.entity.Enums;
import com.bsptp.server.entity.UserEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<UserEntity> findByRoleAndStatus(Enums.UserRole role, Enums.UserStatus status);
}
