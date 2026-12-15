package com.vetassist.repository;

import com.vetassist.entity.GuestHealthCase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface GuestHealthCaseRepository extends JpaRepository<GuestHealthCase, UUID> {
    Optional<GuestHealthCase> findByIdAndSessionHashAndExpiresAtAfter(UUID id, String sessionHash, Instant now);
    void deleteAllByExpiresAtBefore(Instant now);
}
