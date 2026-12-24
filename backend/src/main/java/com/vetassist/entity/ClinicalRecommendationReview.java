package com.vetassist.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="clinical_recommendation_reviews",uniqueConstraints=@UniqueConstraint(columnNames={"protocol_id","recommendation_key","language"}))
public class ClinicalRecommendationReview {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="protocol_id",nullable=false) public ClinicalReviewRecord protocol;
    @Column(name="recommendation_key",nullable=false,length=36) public String recommendationKey;
    @Column(nullable=false,length=2) public String language;
    @Column(nullable=false,length=8) public String decision;
    @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="reviewer_id",nullable=false) public AppUser reviewer;
    @Column(name="reviewer_license",nullable=false,length=120) public String reviewerLicense;
    @Column(name="reviewed_at",nullable=false) public Instant reviewedAt;
    @Column(name="review_note",nullable=false,length=1000) public String note;
}