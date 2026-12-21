package com.vetassist.repository;

import com.vetassist.entity.HealthAssessmentMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HealthAssessmentMessageRepository extends JpaRepository<HealthAssessmentMessage, Long> {
    java.util.Optional<HealthAssessmentMessage> findByAssessment_IdAndSubmissionKey(Long id,String key);
    List<HealthAssessmentMessage> findAllByAssessment_IdOrderByCreatedAtAscIdAsc(Long assessmentId);
}
