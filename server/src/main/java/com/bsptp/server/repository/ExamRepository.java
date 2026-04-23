package com.bsptp.server.repository;

import com.bsptp.server.entity.ExamEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamRepository extends JpaRepository<ExamEntity, Long> {

    Optional<ExamEntity> findByCourseId(Long courseId);
}
