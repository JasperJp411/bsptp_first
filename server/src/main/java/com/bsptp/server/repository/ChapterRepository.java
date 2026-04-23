package com.bsptp.server.repository;

import com.bsptp.server.entity.ChapterEntity;
import com.bsptp.server.entity.CourseEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChapterRepository extends JpaRepository<ChapterEntity, Long> {

    List<ChapterEntity> findByCourseOrderBySortNumAsc(CourseEntity course);

    List<ChapterEntity> findByCourseId(Long courseId);

    List<ChapterEntity> findByCourseIdOrderBySortNumAsc(Long courseId);
}
