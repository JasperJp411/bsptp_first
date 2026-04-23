package com.bsptp.server.repository;

import com.bsptp.server.entity.ExamQuestionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestionEntity, Long> {

    List<ExamQuestionEntity> findByExamIdOrderByQuestionIndexAsc(Long examId);

    void deleteByExamId(Long examId);
}
