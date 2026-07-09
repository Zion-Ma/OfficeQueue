package com.officequeue.service;

import com.officequeue.exception.AlreadyClaimedException;
import com.officequeue.model.Question;
import com.officequeue.model.QuestionStatus;
import com.officequeue.model.Role;
import com.officequeue.model.User;
import com.officequeue.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionServiceClaimTest {

    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private CourseService courseService;
    @Mock
    private EnrollmentService enrollmentService;
    @Mock
    private CustomFieldValidationService customFieldValidationService;
    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private QuestionService questionService;

    private User ta;
    private Question queued;

    @BeforeEach
    void setUp() {
        ta = new User("ta@example.com", "hash", "TA");
        ta.setId("ta-1");
        queued = new Question();
        queued.setId("q-1");
        queued.setCourseId("c-1");
        queued.setStatus(QuestionStatus.QUEUED);
    }

    @Test
    void claimSucceedsWhenFindAndModifyReturnsDocument() {
        when(enrollmentService.reload(ta)).thenReturn(ta);
        when(questionRepository.findById("q-1")).thenReturn(Optional.of(queued));
        when(enrollmentService.requireRoleAtLeast(ta, "c-1", Role.TA)).thenReturn(Role.TA);

        Question claimed = new Question();
        claimed.setId("q-1");
        claimed.setStatus(QuestionStatus.CLAIMED);
        claimed.setClaimedBy("ta-1");
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(Question.class))).thenReturn(claimed);

        Question result = questionService.claimQuestion(ta, "q-1");
        assertEquals(QuestionStatus.CLAIMED, result.getStatus());
        assertEquals("ta-1", result.getClaimedBy());
        verify(mongoTemplate).findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(Question.class));
    }

    @Test
    void claimThrowsWhenAlreadyClaimed() {
        when(enrollmentService.reload(ta)).thenReturn(ta);
        when(questionRepository.findById("q-1")).thenReturn(Optional.of(queued));
        when(enrollmentService.requireRoleAtLeast(ta, "c-1", Role.TA)).thenReturn(Role.TA);
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(Question.class))).thenReturn(null);

        assertThrows(AlreadyClaimedException.class, () -> questionService.claimQuestion(ta, "q-1"));
    }
}
