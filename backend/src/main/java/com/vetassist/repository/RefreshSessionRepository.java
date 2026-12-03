package com.vetassist.repository;
import com.vetassist.entity.RefreshSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface RefreshSessionRepository extends JpaRepository<RefreshSession,Long> { Optional<RefreshSession> findByTokenHashAndRevokedFalse(String tokenHash);java.util.List<RefreshSession> findAllByUserIdAndRevokedFalse(Long userId); }
