package com.bsptp.server.repository;

import com.bsptp.server.entity.AnswerEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnswerRepository extends JpaRepository<AnswerEntity, Long> {

    Optional<AnswerEntity> findByQuestionId(Long questionId);
}
