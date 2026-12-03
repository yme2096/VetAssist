package com.vetassist.repository;
import com.vetassist.entity.AccountActionToken;
import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.Lock;import org.springframework.data.jpa.repository.Query;import org.springframework.data.repository.query.Param;import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface AccountActionTokenRepository extends JpaRepository<AccountActionToken,Long> {
 Optional<AccountActionToken> findByTokenHashAndPurposeAndConsumedAtIsNull(String hash,String purpose);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select t from AccountActionToken t where t.tokenHash=:hash and t.purpose=:purpose and t.consumedAt is null") Optional<AccountActionToken> lockByTokenHashAndPurpose(@Param("hash") String hash,@Param("purpose") String purpose);
 void deleteByUser_IdAndPurposeAndConsumedAtIsNull(Long userId,String purpose);
}
