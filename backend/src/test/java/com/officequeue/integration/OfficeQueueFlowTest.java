package com.officequeue.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.officequeue.dto.AskQuestionRequest;
import com.officequeue.dto.CustomFieldsUpdateRequest;
import com.officequeue.dto.RegisterRequest;
import com.officequeue.dto.ResolveQuestionRequest;
import com.officequeue.model.CustomFieldDefinition;
import com.officequeue.model.CustomFieldType;
import com.officequeue.model.Question;
import com.officequeue.model.QuestionStatus;
import com.officequeue.model.User;
import com.officequeue.repository.QuestionRepository;
import com.officequeue.repository.UserRepository;
import com.officequeue.service.QuestionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OfficeQueueFlowTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer(DockerImageName.parse("mongo:7"));

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void fullFlowRegisterCourseAskClaimResolveFaq() throws Exception {
        String instructorToken = register("instructor@example.com", "password123", "Instructor");
        String studentToken = register("student@example.com", "password123", "Student");
        String taToken = register("ta@example.com", "password123", "TA");

        String courseJson = mockMvc.perform(post("/courses")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "CS101",
                                "name", "Intro Systems",
                                "term", "Fall 2026",
                                "topics", List.of("Pointers", "Memory")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("CS101"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String courseId = objectMapper.readTree(courseJson).get("id").asText();

        mockMvc.perform(post("/courses/join")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "CS101"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/courses/" + courseId + "/staff")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "ta@example.com",
                                "action", "ADD"))))
                .andExpect(status().isOk());

        CustomFieldsUpdateRequest fields = new CustomFieldsUpdateRequest();
        fields.setCustomFields(List.of(
                new CustomFieldDefinition("vm", "VM image", CustomFieldType.TEXT, List.of(), true),
                new CustomFieldDefinition("part", "Part", CustomFieldType.SELECT, List.of("A", "B"), true)));
        mockMvc.perform(patch("/courses/" + courseId + "/custom-fields")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fields)))
                .andExpect(status().isOk());

        AskQuestionRequest ask = new AskQuestionRequest();
        ask.setTitle("Segfault in lab 2");
        ask.setBody("My program crashes when freeing memory");
        ask.setTopic("Memory");
        ask.setCustomFieldValues(Map.of("vm", "ubuntu-22", "part", "A"));

        String questionJson = mockMvc.perform(post("/courses/" + courseId + "/questions")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ask)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String questionId = objectMapper.readTree(questionJson).get("id").asText();

        mockMvc.perform(patch("/questions/" + questionId + "/claim")
                        .header("Authorization", "Bearer " + taToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLAIMED"));

        ResolveQuestionRequest resolve = new ResolveQuestionRequest();
        resolve.setAnswer("You freed the same pointer twice. Remove the second free.");
        mockMvc.perform(patch("/questions/" + questionId + "/resolve")
                        .header("Authorization", "Bearer " + taToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolve)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(get("/courses/" + courseId + "/faq")
                        .header("Authorization", "Bearer " + studentToken)
                        .param("q", "segfault")
                        .param("topic", "Memory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Segfault in lab 2"))
                .andExpect(jsonPath("$[0].answer").exists());

        mockMvc.perform(get("/courses/" + courseId + "/dashboard")
                        .header("Authorization", "Bearer " + instructorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topicFrequency").isArray());
    }

    @Test
    void concurrentClaimsOnlyOneSucceeds() throws Exception {
        String instructorToken = register("inst2@example.com", "password123", "Inst");
        String ta1Token = register("ta1@example.com", "password123", "TA1");
        String ta2Token = register("ta2@example.com", "password123", "TA2");
        String studentToken = register("stu2@example.com", "password123", "Stu");

        String courseJson = mockMvc.perform(post("/courses")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "CS202",
                                "name", "Concurrency",
                                "term", "Fall 2026",
                                "topics", List.of("Locks")))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String courseId = objectMapper.readTree(courseJson).get("id").asText();

        mockMvc.perform(post("/courses/join")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "CS202"))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/courses/" + courseId + "/staff")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "ta1@example.com", "action", "ADD"))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/courses/" + courseId + "/staff")
                        .header("Authorization", "Bearer " + instructorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "ta2@example.com", "action", "ADD"))))
                .andExpect(status().isOk());

        AskQuestionRequest ask = new AskQuestionRequest();
        ask.setTitle("Race condition");
        ask.setBody("Two threads update shared state");
        ask.setTopic("Locks");
        String questionJson = mockMvc.perform(post("/courses/" + courseId + "/questions")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ask)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String questionId = objectMapper.readTree(questionJson).get("id").asText();

        User ta1 = userRepository.findByEmail("ta1@example.com").orElseThrow();
        User ta2 = userRepository.findByEmail("ta2@example.com").orElseThrow();

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();

        Future<?> f1 = pool.submit(() -> {
            try {
                start.await();
                questionService.claimQuestion(ta1, questionId);
                successes.incrementAndGet();
            } catch (Exception e) {
                failures.incrementAndGet();
            }
        });
        Future<?> f2 = pool.submit(() -> {
            try {
                start.await();
                questionService.claimQuestion(ta2, questionId);
                successes.incrementAndGet();
            } catch (Exception e) {
                failures.incrementAndGet();
            }
        });
        start.countDown();
        f1.get();
        f2.get();
        pool.shutdown();

        assertEquals(1, successes.get());
        assertEquals(1, failures.get());
        Question claimed = questionRepository.findById(questionId).orElseThrow();
        assertEquals(QuestionStatus.CLAIMED, claimed.getStatus());
        assertTrue(List.of(ta1.getId(), ta2.getId()).contains(claimed.getClaimedBy()));
    }

    private String register(String email, String password, String displayName) throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setEmail(email);
        request.setPassword(password);
        request.setDisplayName(displayName);
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }
}
