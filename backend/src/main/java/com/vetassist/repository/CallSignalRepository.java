package com.vetassist.repository;import com.vetassist.entity.CallSignal;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface CallSignalRepository extends JpaRepository<CallSignal,Long>{List<CallSignal> findAllByCall_IdAndIdGreaterThanOrderByIdAsc(Long id,Long afterId);}
