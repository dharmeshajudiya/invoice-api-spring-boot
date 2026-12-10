package com.dharmesh.invoice.auth;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

  /**
   * Loads a token with a row lock so two concurrent refreshes with the same token are serialized:
   * the second one sees it revoked and is treated as reuse.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select t from RefreshToken t where t.tokenHash = :tokenHash")
  Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      update RefreshToken t set t.revokedAt = :now, t.updatedAt = :now
      where t.user = :user and t.revokedAt is null
      """)
  int revokeAllActive(User user, Instant now);
}
