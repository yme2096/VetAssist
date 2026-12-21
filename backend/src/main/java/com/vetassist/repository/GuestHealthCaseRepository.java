package com.vetassist.repository;

import com.vetassist.entity.GuestHealthCase;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface GuestHealthCaseRepository extends JpaRepository<GuestHealthCase, UUID> {
    Optional<GuestHealthCase> findBySessionHashAndExpiresAtAfter(String sessionHash, Instant now);
    Optional<GuestHealthCase> findByIdAndSessionHashAndExpiresAtAfter(UUID id, String sessionHash, Instant now);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GuestHealthCase> findLockedByIdAndSessionHashAndExpiresAtAfter(UUID id, String sessionHash, Instant now);
    void deleteAllByExpiresAtBefore(Instant now);
}
