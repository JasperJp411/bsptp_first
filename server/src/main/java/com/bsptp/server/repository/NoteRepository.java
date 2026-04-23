package com.bsptp.server.repository;

import com.bsptp.server.entity.NoteEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<NoteEntity, Long> {

    List<NoteEntity> findByUserIdAndChapterCourseIdOrderByCreatedAtDesc(Long userId, Long courseId);
}
