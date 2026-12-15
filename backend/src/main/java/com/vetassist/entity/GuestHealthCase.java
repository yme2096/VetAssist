package com.vetassist.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "guest_health_cases")
public class GuestHealthCase {
    @Id public UUID id = UUID.randomUUID();
    @Column(name = "session_hash", nullable = false, unique = true, length = 64) public String sessionHash;
    @Column(name = "assessment_json", nullable = false, columnDefinition = "text") public String assessmentJson;
    @Column(name = "result_json", nullable = false, columnDefinition = "text") public String resultJson;
    @Column(name = "messages_json", nullable = false, columnDefinition = "text") public String messagesJson;
    @Column(nullable = false) public boolean emergency;
    @Column(name = "created_at", nullable = false) public Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false) public Instant updatedAt = Instant.now();
    @Column(name = "expires_at", nullable = false) public Instant expiresAt;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "claimed_owner_id") public AppUser claimedOwner;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "linked_animal_id") public Animal linkedAnimal;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "linked_assessment_id") public HealthAssessment linkedAssessment;
}
