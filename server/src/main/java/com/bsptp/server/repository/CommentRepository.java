package com.bsptp.server.repository;

import com.bsptp.server.entity.CommentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {

    List<CommentEntity> findByCourseIdOrderByCreatedAtDesc(Long courseId);
}
