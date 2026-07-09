package com.officequeue.repository;

import com.officequeue.model.Question;
import com.officequeue.model.QuestionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface QuestionRepository extends MongoRepository<Question, String> {
    Page<Question> findByCourseIdAndStatusInOrderByCreatedAtAsc(
            String courseId, List<QuestionStatus> statuses, Pageable pageable);

    long countByCourseIdAndStatusAndCreatedAtBefore(String courseId, QuestionStatus status, Instant createdAt);

    List<Question> findByCourseIdAndStatus(String courseId, QuestionStatus status);
}
