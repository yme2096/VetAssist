package com.vetassist.repository;
import com.vetassist.entity.Farm;import org.springframework.data.jpa.repository.JpaRepository;import java.util.Optional;
public interface FarmRepository extends JpaRepository<Farm,Long>{Optional<Farm> findByOwner_Id(Long ownerId);}
