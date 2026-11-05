package com.vetassist.repository;
import com.vetassist.entity.ConsultationMessage;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface ConsultationMessageRepository extends JpaRepository<ConsultationMessage,Long>{List<ConsultationMessage> findAllByConsultation_IdOrderByCreatedAtAscIdAsc(Long id);}
