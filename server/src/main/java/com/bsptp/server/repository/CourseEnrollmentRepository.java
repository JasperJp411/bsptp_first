package com.bsptp.server.repository;

import com.bsptp.server.entity.CourseEnrollmentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollmentEntity, Long> {

    Optional<CourseEnrollmentEntity> findByCourseIdAndUserId(Long courseId, Long userId);

    List<CourseEnrollmentEntity> findByUserId(Long userId);
}
