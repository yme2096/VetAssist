package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="veterinary_knowledge_sources") public class VeterinaryKnowledgeSource {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,length=200) public String title;@Column(length=100) public String species;@Column(nullable=false,length=500) public String topicTags;@Column(length=1000) public String sourceUrl;
 @Column(nullable=false,columnDefinition="text") public String content;@Column(nullable=false,length=20) public String status="PENDING";
 @ManyToOne(optional=false) @JoinColumn(name="submitted_by",nullable=false) public AppUser submittedBy;@ManyToOne @JoinColumn(name="reviewed_by") public AppUser reviewedBy;
 @Column(nullable=false) public Instant submittedAt=Instant.now();public Instant reviewedAt;@Column(length=1000) public String reviewNote;public Instant withdrawnAt;@ManyToOne @JoinColumn(name="withdrawn_by") public AppUser withdrawnBy;@Column(length=1000) public String withdrawalNote;
}
