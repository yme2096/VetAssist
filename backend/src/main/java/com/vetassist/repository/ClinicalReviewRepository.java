package com.vetassist.repository;
import com.vetassist.entity.ClinicalReviewRecord;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface ClinicalReviewRepository extends JpaRepository<ClinicalReviewRecord,Long> {
    List<ClinicalReviewRecord> findAllByOrderBySubmittedAtDesc();
    List<ClinicalReviewRecord> findAllBySeriesIdOrderByVersionDesc(UUID seriesId);
    List<ClinicalReviewRecord> findAllByRecordTypeAndStatus(String type,String status);
    List<ClinicalReviewRecord> findAllByRecordTypeAndStatusAndTopic(String type,String status,String topic);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ClinicalReviewRecord r where r.id=:id")
    Optional<ClinicalReviewRecord> lock(@Param("id") Long id);
}
