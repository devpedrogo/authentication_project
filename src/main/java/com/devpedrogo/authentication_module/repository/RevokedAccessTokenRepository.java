package com.devpedrogo.authentication_module.repository;

import com.devpedrogo.authentication_module.domain.entity.RevokedAccessToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface RevokedAccessTokenRepository extends JpaRepository<RevokedAccessToken, String> {

    boolean existsByTokenIdAndExpiresAtAfter(String tokenId, Instant now);

    long deleteByExpiresAtBefore(Instant expiration);
}
