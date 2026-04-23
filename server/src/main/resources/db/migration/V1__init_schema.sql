﻿CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    email VARCHAR(100) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    institution VARCHAR(100),
    title VARCHAR(50),
    experience VARCHAR(200),
    position VARCHAR(50),
    phone VARCHAR(20),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reject_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_institution ON users(institution);

CREATE TABLE IF NOT EXISTS teachers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    title VARCHAR(50),
    experience VARCHAR(200),
    position VARCHAR(50),
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_teachers_email UNIQUE (email)
);

CREATE INDEX idx_teachers_name ON teachers(name);

CREATE TABLE IF NOT EXISTS files (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL,
    size BIGINT NOT NULL,
    url VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS courses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    teacher_id BIGINT NOT NULL,
    duration BIGINT NOT NULL,
    type VARCHAR(20),
    category VARCHAR(20),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_courses_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(id)
);

CREATE INDEX idx_courses_teacher_id ON courses(teacher_id);
CREATE INDEX idx_courses_type ON courses(type);
CREATE INDEX idx_courses_category ON courses(category);

CREATE TABLE IF NOT EXISTS chapters (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    sort_num INT NOT NULL,
    description TEXT,
    duration BIGINT NOT NULL,
    video_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_chapters_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_chapters_video FOREIGN KEY (video_id) REFERENCES files(id)
);

CREATE INDEX idx_chapters_course_id ON chapters(course_id);

CREATE TABLE IF NOT EXISTS attachments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    chapter_id BIGINT NOT NULL,
    file_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_attachments_chapter FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    CONSTRAINT fk_attachments_file FOREIGN KEY (file_id) REFERENCES files(id)
);

CREATE INDEX idx_attachments_chapter_id ON attachments(chapter_id);
CREATE INDEX idx_attachments_file_id ON attachments(file_id);

CREATE TABLE IF NOT EXISTS chapter_user_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    chapter_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    max_progress INT NOT NULL,
    last_progress INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    is_finished BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_chapter_user UNIQUE (chapter_id, user_id),
    CONSTRAINT fk_chapter_progress_chapter FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    CONSTRAINT fk_chapter_progress_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_chapter_progress_user_id ON chapter_user_progress(user_id);

CREATE TABLE IF NOT EXISTS course_user_enrollment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    is_mark BOOLEAN NOT NULL DEFAULT FALSE,
    mark INT,
    is_finished BOOLEAN NOT NULL DEFAULT FALSE,
    is_exam BOOLEAN NOT NULL DEFAULT FALSE,
    ddl_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    progress INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_course_user UNIQUE (course_id, user_id),
    CONSTRAINT fk_enrollment_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_enrollment_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_enrollment_user_id ON course_user_enrollment(user_id);
CREATE INDEX idx_enrollment_is_mark ON course_user_enrollment(is_mark);

CREATE TABLE IF NOT EXISTS comments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    rating INT NOT NULL DEFAULT 5,
    anonymous BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_comments_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_comments_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_comments_course_id ON comments(course_id);
CREATE INDEX idx_comments_user_id ON comments(user_id);

CREATE TABLE IF NOT EXISTS notes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    chapter_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notes_chapter FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    CONSTRAINT fk_notes_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_notes_chapter_id ON notes(chapter_id);
CREATE INDEX idx_notes_user_id ON notes(user_id);

CREATE TABLE IF NOT EXISTS tags (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_tags_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    content TEXT NOT NULL,
    question_type VARCHAR(20) NOT NULL,
    difficulty VARCHAR(20) NOT NULL DEFAULT 'medium',
    tag_id BIGINT,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    options_json TEXT,
    CONSTRAINT fk_questions_tag FOREIGN KEY (tag_id) REFERENCES tags(id)
);

CREATE INDEX idx_questions_type ON questions(question_type);
CREATE INDEX idx_questions_difficulty ON questions(difficulty);

CREATE TABLE IF NOT EXISTS answers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    question_id BIGINT NOT NULL,
    answer TEXT NOT NULL,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_answers_question FOREIGN KEY (question_id) REFERENCES questions(id)
);

CREATE INDEX idx_answers_question_id ON answers(question_id);

CREATE TABLE IF NOT EXISTS exams (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    is_course_exam BOOLEAN NOT NULL DEFAULT TRUE,
    course_id BIGINT,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    duration BIGINT NOT NULL,
    total_score INT NOT NULL,
    pass_score INT NOT NULL,
    start_time TIMESTAMP,
    end_time TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exams_course FOREIGN KEY (course_id) REFERENCES courses(id)
);

CREATE INDEX idx_exams_course_id ON exams(course_id);
CREATE INDEX idx_exams_is_course_exam ON exams(is_course_exam);

CREATE TABLE IF NOT EXISTS exam_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_index INT NOT NULL,
    score INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_exam_questions_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_exam_questions_question FOREIGN KEY (question_id) REFERENCES questions(id)
);

CREATE INDEX idx_exam_questions_exam_id ON exam_questions(exam_id);
CREATE INDEX idx_exam_questions_question_id ON exam_questions(question_id);

CREATE TABLE IF NOT EXISTS exam_user_attempts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    score INT,
    is_pass BOOLEAN NOT NULL DEFAULT FALSE,
    is_graded BOOLEAN NOT NULL DEFAULT TRUE,
    start_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_exam_attempts_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_exam_attempts_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_exam_attempts_exam_id ON exam_user_attempts(exam_id);
CREATE INDEX idx_exam_attempts_user_id ON exam_user_attempts(user_id);
CREATE INDEX idx_exam_attempts_pass ON exam_user_attempts(is_pass);

CREATE TABLE IF NOT EXISTS exam_user_answers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_user_attempt_id BIGINT NOT NULL,
    exam_question_id BIGINT NOT NULL,
    answer TEXT NOT NULL,
    score INT,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_exam_user_answers_attempt FOREIGN KEY (exam_user_attempt_id) REFERENCES exam_user_attempts(id),
    CONSTRAINT fk_exam_user_answers_question FOREIGN KEY (exam_question_id) REFERENCES exam_questions(id)
);

CREATE INDEX idx_exam_user_answers_attempt_id ON exam_user_answers(exam_user_attempt_id);
CREATE INDEX idx_exam_user_answers_question_id ON exam_user_answers(exam_question_id);
