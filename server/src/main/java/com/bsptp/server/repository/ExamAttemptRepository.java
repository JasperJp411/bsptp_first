package com.bsptp.server.repository;

import com.bsptp.server.entity.ExamAttemptEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamAttemptRepository extends JpaRepository<ExamAttemptEntity, Long> {

    Optional<ExamAttemptEntity> findTopByExamIdAndUserIdOrderByCreatedAtDesc(Long examId, Long userId);
}
