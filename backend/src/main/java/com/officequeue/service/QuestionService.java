package com.officequeue.service;

import com.officequeue.dto.AskQuestionRequest;
import com.officequeue.dto.QueueItemResponse;
import com.officequeue.dto.ResolveQuestionRequest;
import com.officequeue.exception.AlreadyClaimedException;
import com.officequeue.exception.BadRequestException;
import com.officequeue.exception.ForbiddenException;
import com.officequeue.exception.NotFoundException;
import com.officequeue.model.Course;
import com.officequeue.model.Question;
import com.officequeue.model.QuestionStatus;
import com.officequeue.model.Role;
import com.officequeue.model.User;
import com.officequeue.repository.QuestionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.TextCriteria;
import org.springframework.data.mongodb.core.query.TextQuery;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final CustomFieldValidationService customFieldValidationService;
    private final MongoTemplate mongoTemplate;

    public QuestionService(
            QuestionRepository questionRepository,
            CourseService courseService,
            EnrollmentService enrollmentService,
            CustomFieldValidationService customFieldValidationService,
            MongoTemplate mongoTemplate) {
        this.questionRepository = questionRepository;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.customFieldValidationService = customFieldValidationService;
        this.mongoTemplate = mongoTemplate;
    }

    public Question askQuestion(User user, String courseId, AskQuestionRequest request) {
        User fresh = enrollmentService.reload(user);
        enrollmentService.requireEnrollment(fresh, courseId);
        Course course = courseService.getCourse(courseId);

        if (!course.getTopics().contains(request.getTopic())) {
            throw new BadRequestException("Topic must be one of the course topics");
        }
        customFieldValidationService.validateValues(course.getCustomFields(), request.getCustomFieldValues());

        Question question = new Question();
        question.setCourseId(courseId);
        question.setStudentId(fresh.getId());
        question.setTitle(request.getTitle().trim());
        question.setBody(request.getBody().trim());
        question.setTopic(request.getTopic());
        question.setCustomFieldValues(
                request.getCustomFieldValues() != null
                        ? new HashMap<>(request.getCustomFieldValues())
                        : new HashMap<>());
        question.setStatus(QuestionStatus.QUEUED);
        question.setCreatedAt(Instant.now());
        return questionRepository.save(question);
    }

    public Page<QueueItemResponse> getQueue(User user, String courseId, int page, int size) {
        User fresh = enrollmentService.reload(user);
        enrollmentService.requireEnrollment(fresh, courseId);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Question> questions = questionRepository.findByCourseIdAndStatusInOrderByCreatedAtAsc(
                courseId,
                List.of(QuestionStatus.QUEUED, QuestionStatus.CLAIMED),
                pageable);

        List<QueueItemResponse> items = new ArrayList<>();
        for (Question question : questions.getContent()) {
            long position = 0;
            if (question.getStatus() == QuestionStatus.QUEUED) {
                position = questionRepository.countByCourseIdAndStatusAndCreatedAtBefore(
                        courseId, QuestionStatus.QUEUED, question.getCreatedAt()) + 1;
            }
            items.add(QueueItemResponse.from(question, position));
        }
        return new PageImpl<>(items, pageable, questions.getTotalElements());
    }

    public Question claimQuestion(User user, String questionId) {
        User fresh = enrollmentService.reload(user);
        Question existing = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException("Question not found"));
        enrollmentService.requireRoleAtLeast(fresh, existing.getCourseId(), Role.TA);

        Query query = Query.query(
                Criteria.where("_id").is(questionId).and("status").is(QuestionStatus.QUEUED));
        Update update = new Update()
                .set("status", QuestionStatus.CLAIMED)
                .set("claimedBy", fresh.getId())
                .set("claimedAt", Instant.now());

        Question result = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Question.class);

        if (result == null) {
            throw new AlreadyClaimedException("This question was just claimed by someone else");
        }
        return result;
    }

    public Question resolveQuestion(User user, String questionId, ResolveQuestionRequest request) {
        User fresh = enrollmentService.reload(user);
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException("Question not found"));
        Role role = enrollmentService.requireRoleAtLeast(fresh, question.getCourseId(), Role.TA);

        if (question.getStatus() != QuestionStatus.CLAIMED) {
            throw new BadRequestException("Only claimed questions can be resolved");
        }
        boolean isClaimant = fresh.getId().equals(question.getClaimedBy());
        boolean isInstructor = role == Role.INSTRUCTOR;
        if (!isClaimant && !isInstructor) {
            throw new ForbiddenException("Only the claimant or an instructor can resolve this question");
        }

        question.setAnswer(request.getAnswer().trim());
        question.setStatus(QuestionStatus.RESOLVED);
        question.setResolvedAt(Instant.now());
        return questionRepository.save(question);
    }

    public List<Question> searchFaq(User user, String courseId, String topic, String q) {
        User fresh = enrollmentService.reload(user);
        enrollmentService.requireEnrollment(fresh, courseId);

        Query query;
        if (q != null && !q.isBlank()) {
            TextCriteria textCriteria = TextCriteria.forDefaultLanguage().matching(q);
            query = TextQuery.queryText(textCriteria).sortByScore();
            query.addCriteria(Criteria.where("courseId").is(courseId).and("status").is(QuestionStatus.RESOLVED));
        } else {
            query = Query.query(Criteria.where("courseId").is(courseId).and("status").is(QuestionStatus.RESOLVED));
        }
        if (topic != null && !topic.isBlank()) {
            query.addCriteria(Criteria.where("topic").is(topic));
        }
        return mongoTemplate.find(query, Question.class);
    }
}
