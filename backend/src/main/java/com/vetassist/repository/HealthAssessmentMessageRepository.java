package com.vetassist.repository;

import com.vetassist.entity.HealthAssessmentMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HealthAssessmentMessageRepository extends JpaRepository<HealthAssessmentMessage, Long> {
    List<HealthAssessmentMessage> findAllByAssessment_IdOrderByCreatedAtAscIdAsc(Long assessmentId);
}
