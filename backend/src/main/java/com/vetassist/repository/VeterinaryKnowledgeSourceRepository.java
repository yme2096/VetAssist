package com.vetassist.repository;
import com.vetassist.entity.VeterinaryKnowledgeSource;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface VeterinaryKnowledgeSourceRepository extends JpaRepository<VeterinaryKnowledgeSource,Long>{List<VeterinaryKnowledgeSource> findAllByStatusOrderBySubmittedAtDesc(String status);}
