package com.vetassist.repository;
import com.vetassist.entity.SecurityEvent;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface SecurityEventRepository extends JpaRepository<SecurityEvent,Long>{List<SecurityEvent> findTop100ByOrderByCreatedAtDesc();long countByEventTypeAndSubjectHash(String eventType,String subjectHash);}
