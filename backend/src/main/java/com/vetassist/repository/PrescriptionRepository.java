package com.vetassist.repository;
import com.vetassist.entity.Prescription;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface PrescriptionRepository extends JpaRepository<Prescription,Long>{List<Prescription> findAllByConsultation_IdOrderByIssuedAtDesc(Long consultationId);List<Prescription> findAllByAnimal_IdOrderByIssuedAtDesc(Long animalId);
 List<Prescription> findTop2ByAnimal_IdAndFarmer_IdOrderByIssuedAtDesc(Long animalId, Long farmerId);
}
