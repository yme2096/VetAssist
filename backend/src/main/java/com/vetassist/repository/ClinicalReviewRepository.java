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
    // Lock the base row without locking nullable reviewer/correction joins on PostgreSQL.
    @Query(value="select id from clinical_review_records where id=:id for update",nativeQuery=true)
    Optional<Long> lockId(@Param("id") Long id);
    default Optional<ClinicalReviewRecord> lock(Long id) {
        return lockId(id).flatMap(this::findById);
    }
}
