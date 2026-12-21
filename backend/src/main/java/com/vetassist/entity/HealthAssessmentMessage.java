package com.vetassist.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "health_assessment_message", indexes = @Index(name = "idx_health_assessment_message_case_time", columnList = "assessment_id, created_at, id"))
public class HealthAssessmentMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    public HealthAssessment assessment;

    @Column(nullable = false, length = 16)
    public String sender;

    @Column(nullable = false, length = 3000)
    public String body;

    @Column(name="submission_key",length=36) public String submissionKey;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}
