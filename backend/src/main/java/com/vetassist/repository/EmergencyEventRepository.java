package com.vetassist.repository;
import com.vetassist.entity.EmergencyEvent;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface EmergencyEventRepository extends JpaRepository<EmergencyEvent,Long>{List<EmergencyEvent> findAllByFarmer_IdOrderByDetectedAtDesc(Long id);Optional<EmergencyEvent> findByIdAndFarmer_Id(Long id,Long farmerId);Optional<EmergencyEvent> findByAssessment_Id(Long id);Optional<EmergencyEvent> findByConsultation_Id(Long id);}
