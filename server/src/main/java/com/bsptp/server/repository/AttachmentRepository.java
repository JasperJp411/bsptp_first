package com.bsptp.server.repository;

import com.bsptp.server.entity.AttachmentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<AttachmentEntity, Long> {

    List<AttachmentEntity> findByChapterCourseIdOrderByCreatedAtDesc(Long courseId);

    List<AttachmentEntity> findAllByOrderByCreatedAtDesc();
}
