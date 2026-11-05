package com.vetassist.repository;import com.vetassist.entity.ConsultationDecline;import org.springframework.data.jpa.repository.JpaRepository;
public interface ConsultationDeclineRepository extends JpaRepository<ConsultationDecline,Long>{boolean existsByConsultation_IdAndVeterinarian_Id(Long consultationId,Long veterinarianId);}
