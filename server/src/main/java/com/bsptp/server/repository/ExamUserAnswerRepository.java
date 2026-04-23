package com.bsptp.server.repository;

import com.bsptp.server.entity.ExamUserAnswerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamUserAnswerRepository extends JpaRepository<ExamUserAnswerEntity, Long> {
}
