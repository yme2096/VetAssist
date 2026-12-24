package com.vetassist.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="clinical_review_records")
public class ClinicalReviewRecord {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="corrected_from_id") public ClinicalReviewRecord correctedFrom;
    @Column(name="series_id",nullable=false) public UUID seriesId;
    @Column(nullable=false) public int version;
    @Column(name="record_type",nullable=false,length=20) public String recordType;
    @Column(nullable=false,length=80) public String topic;
    @Column(nullable=false,length=80) public String species;
    @Column(nullable=false,length=200) public String title;
    @Column(name="content_json",nullable=false,columnDefinition="text") public String contentJson;
    @Column(nullable=false,length=20) public String status;
    @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="submitted_by") public AppUser submittedBy;
    @Column(name="submitted_at",nullable=false) public Instant submittedAt;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="reviewed_by") public AppUser reviewedBy;
    @Column(name="reviewed_at") public Instant reviewedAt;
    @Column(name="reviewer_license",length=120) public String reviewerLicense;
    @Column(name="review_note",length=1000) public String reviewNote;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="review_en_by") public AppUser reviewEnBy;
    @Column(name="review_en_at") public Instant reviewEnAt;
    @Column(name="review_en_license",length=120) public String reviewEnLicense;
    @Column(name="review_en_note",length=1000) public String reviewEnNote;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="review_te_by") public AppUser reviewTeBy;
    @Column(name="review_te_at") public Instant reviewTeAt;
    @Column(name="review_te_license",length=120) public String reviewTeLicense;
    @Column(name="review_te_note",length=1000) public String reviewTeNote;
    @Column(name="withdrawn_at") public Instant withdrawnAt;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="withdrawn_by") public AppUser withdrawnBy;
    @Column(name="withdrawal_note",length=1000) public String withdrawalNote;
}
