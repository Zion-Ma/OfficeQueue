package com.officequeue.controller;

import com.officequeue.dto.ResolveQuestionRequest;
import com.officequeue.model.Question;
import com.officequeue.security.SecurityUtils;
import com.officequeue.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PatchMapping("/{id}/claim")
    public Question claim(@PathVariable String id) {
        return questionService.claimQuestion(SecurityUtils.currentUser(), id);
    }

    @PatchMapping("/{id}/resolve")
    public Question resolve(@PathVariable String id, @Valid @RequestBody ResolveQuestionRequest request) {
        return questionService.resolveQuestion(SecurityUtils.currentUser(), id, request);
    }
}
