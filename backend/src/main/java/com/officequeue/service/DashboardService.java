package com.officequeue.service;

import com.officequeue.dto.DashboardResponse;
import com.officequeue.model.Question;
import com.officequeue.model.QuestionStatus;
import com.officequeue.model.Role;
import com.officequeue.model.User;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    private final MongoTemplate mongoTemplate;
    private final EnrollmentService enrollmentService;

    public DashboardService(MongoTemplate mongoTemplate, EnrollmentService enrollmentService) {
        this.mongoTemplate = mongoTemplate;
        this.enrollmentService = enrollmentService;
    }

    public DashboardResponse getDashboard(User user, String courseId) {
        enrollmentService.requireRoleAtLeast(enrollmentService.reload(user), courseId, Role.INSTRUCTOR);

        List<DashboardResponse.TopicCount> topicFrequency = topicFrequency(courseId);
        List<DashboardResponse.TopicAvgResolution> avgResolution = averageResolution(courseId);
        List<DashboardResponse.QueueDepthPoint> depth = queueDepthOverTime(courseId);
        return new DashboardResponse(topicFrequency, avgResolution, depth);
    }

    private List<DashboardResponse.TopicCount> topicFrequency(String courseId) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("courseId").is(courseId).and("status").is(QuestionStatus.RESOLVED)),
                Aggregation.group("topic").count().as("count"),
                Aggregation.project("count").and("_id").as("topic"));
        AggregationResults<DashboardResponse.TopicCount> results =
                mongoTemplate.aggregate(aggregation, "questions", DashboardResponse.TopicCount.class);
        return results.getMappedResults();
    }

    private List<DashboardResponse.TopicAvgResolution> averageResolution(String courseId) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("courseId").is(courseId)
                        .and("status").is(QuestionStatus.RESOLVED)
                        .and("resolvedAt").ne(null)
                        .and("createdAt").ne(null)),
                Aggregation.project("topic")
                        .andExpression("subtract(resolvedAt, createdAt)").as("durationMs"),
                Aggregation.group("topic").avg("durationMs").as("averageMs"),
                Aggregation.project("averageMs").and("_id").as("topic"));
        AggregationResults<DashboardResponse.TopicAvgResolution> results =
                mongoTemplate.aggregate(aggregation, "questions", DashboardResponse.TopicAvgResolution.class);
        return results.getMappedResults();
    }

    private List<DashboardResponse.QueueDepthPoint> queueDepthOverTime(String courseId) {
        Query boundsQuery = Query.query(Criteria.where("courseId").is(courseId));
        boundsQuery.fields().include("createdAt");
        List<Question> questions = mongoTemplate.find(boundsQuery, Question.class);
        if (questions.isEmpty()) {
            return List.of();
        }

        Instant earliest = questions.stream()
                .map(Question::getCreatedAt)
                .filter(t -> t != null)
                .min(Instant::compareTo)
                .orElse(Instant.now());
        Instant latest = Instant.now();
        long hours = Duration.between(earliest, latest).toHours();
        ChronoUnit unit = hours > 24 * 14 ? ChronoUnit.DAYS : ChronoUnit.HOURS;
        DateTimeFormatter formatter = unit == ChronoUnit.DAYS
                ? DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC)
                : DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:00").withZone(ZoneOffset.UTC);

        Instant cursor = earliest.truncatedTo(unit);
        Instant end = latest.truncatedTo(unit);
        List<DashboardResponse.QueueDepthPoint> points = new ArrayList<>();
        while (!cursor.isAfter(end)) {
            Instant bucketTime = cursor;
            Query depthQuery = new Query(new Criteria().andOperator(
                    Criteria.where("courseId").is(courseId),
                    Criteria.where("createdAt").lte(bucketTime),
                    new Criteria().orOperator(
                            Criteria.where("resolvedAt").gt(bucketTime),
                            Criteria.where("resolvedAt").is(null))));
            long depth = mongoTemplate.count(depthQuery, Question.class);
            points.add(new DashboardResponse.QueueDepthPoint(formatter.format(bucketTime), depth));
            cursor = cursor.plus(1, unit);
            if (points.size() > 200) {
                break;
            }
        }
        return points;
    }
}
