package com.borrowbox.repository;

import com.borrowbox.entity.BlacklistedToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;

public interface BlacklistedTokenRepository extends JpaRepository<BlacklistedToken, Long> {
    boolean existsByTokenHash(String tokenHash);
    void deleteByExpiresAtBefore(Instant cutoff);
}
