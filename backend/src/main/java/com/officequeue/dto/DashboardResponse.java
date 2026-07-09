package com.officequeue.dto;

import java.util.List;
import java.util.Map;

public class DashboardResponse {
    private List<TopicCount> topicFrequency;
    private List<TopicAvgResolution> averageResolutionTimeMs;
    private List<QueueDepthPoint> queueDepthOverTime;

    public DashboardResponse() {
    }

    public DashboardResponse(
            List<TopicCount> topicFrequency,
            List<TopicAvgResolution> averageResolutionTimeMs,
            List<QueueDepthPoint> queueDepthOverTime) {
        this.topicFrequency = topicFrequency;
        this.averageResolutionTimeMs = averageResolutionTimeMs;
        this.queueDepthOverTime = queueDepthOverTime;
    }

    public List<TopicCount> getTopicFrequency() {
        return topicFrequency;
    }

    public void setTopicFrequency(List<TopicCount> topicFrequency) {
        this.topicFrequency = topicFrequency;
    }

    public List<TopicAvgResolution> getAverageResolutionTimeMs() {
        return averageResolutionTimeMs;
    }

    public void setAverageResolutionTimeMs(List<TopicAvgResolution> averageResolutionTimeMs) {
        this.averageResolutionTimeMs = averageResolutionTimeMs;
    }

    public List<QueueDepthPoint> getQueueDepthOverTime() {
        return queueDepthOverTime;
    }

    public void setQueueDepthOverTime(List<QueueDepthPoint> queueDepthOverTime) {
        this.queueDepthOverTime = queueDepthOverTime;
    }

    public static class TopicCount {
        private String topic;
        private long count;

        public TopicCount() {
        }

        public TopicCount(String topic, long count) {
            this.topic = topic;
            this.count = count;
        }

        public String getTopic() {
            return topic;
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }

    public static class TopicAvgResolution {
        private String topic;
        private double averageMs;

        public TopicAvgResolution() {
        }

        public TopicAvgResolution(String topic, double averageMs) {
            this.topic = topic;
            this.averageMs = averageMs;
        }

        public String getTopic() {
            return topic;
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }

        public double getAverageMs() {
            return averageMs;
        }

        public void setAverageMs(double averageMs) {
            this.averageMs = averageMs;
        }
    }

    public static class QueueDepthPoint {
        private String bucket;
        private long depth;

        public QueueDepthPoint() {
        }

        public QueueDepthPoint(String bucket, long depth) {
            this.bucket = bucket;
            this.depth = depth;
        }

        public String getBucket() {
            return bucket;
        }

        public void setBucket(String bucket) {
            this.bucket = bucket;
        }

        public long getDepth() {
            return depth;
        }

        public void setDepth(long depth) {
            this.depth = depth;
        }
    }
}
