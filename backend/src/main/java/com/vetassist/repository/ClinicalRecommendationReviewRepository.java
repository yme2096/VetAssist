package com.vetassist.repository;

import com.vetassist.entity.ClinicalRecommendationReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClinicalRecommendationReviewRepository extends JpaRepository<ClinicalRecommendationReview,Long> {
    List<ClinicalRecommendationReview> findAllByProtocol_Id(Long id);
}