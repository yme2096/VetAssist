package com.vetassist.repository;
import com.vetassist.entity.VetCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface VetCredentialRepository extends JpaRepository<VetCredential,Long> { Optional<VetCredential> findByVeterinarian_Id(Long id); }
