package com.vetassist.repository;import com.vetassist.entity.CallSession;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface CallSessionRepository extends JpaRepository<CallSession,Long>{List<CallSession> findAllByConsultation_IdOrderByCreatedAtDesc(Long id);}
