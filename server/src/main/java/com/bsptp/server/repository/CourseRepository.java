package com.bsptp.server.repository;

import com.bsptp.server.entity.CourseEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<CourseEntity, Long> {

    List<CourseEntity> findByNameContainingIgnoreCase(String name);

    List<CourseEntity> findByTypeIgnoreCase(String type);

    List<CourseEntity> findByNameContainingIgnoreCaseAndTypeIgnoreCase(String name, String type);
}
