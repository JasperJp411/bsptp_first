package com.bsptp.server.repository;

import com.bsptp.server.entity.TeacherEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeacherRepository extends JpaRepository<TeacherEntity, Long> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<TeacherEntity> findByEmailIgnoreCase(String email);
}
