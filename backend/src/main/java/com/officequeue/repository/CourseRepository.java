package com.officequeue.repository;

import com.officequeue.model.Course;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends MongoRepository<Course, String> {
    Optional<Course> findByCodeIgnoreCase(String code);
    List<Course> findByIdIn(List<String> ids);
}
