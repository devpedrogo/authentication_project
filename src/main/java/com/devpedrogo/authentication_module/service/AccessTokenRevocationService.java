package com.devpedrogo.authentication_module.service;

import com.devpedrogo.authentication_module.domain.entity.RevokedAccessToken;
import com.devpedrogo.authentication_module.repository.RevokedAccessTokenRepository;
import com.devpedrogo.authentication_module.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AccessTokenRevocationService {

    private final RevokedAccessTokenRepository revokedAccessTokenRepository;
    private final JwtService jwtService;

    public boolean isRevoked(String token) {
        return revokedAccessTokenRepository.existsByTokenIdAndExpiresAtAfter(
                jwtService.getRevocationId(token),
                Instant.now()
        );
    }

    @Transactional
    public void revoke(String token) {
        String tokenId = jwtService.getRevocationId(token);
        if (revokedAccessTokenRepository.existsById(tokenId)) {
            return;
        }

        revokedAccessTokenRepository.save(RevokedAccessToken.builder()
                .tokenId(tokenId)
                .expiresAt(jwtService.extractExpiration(token))
                .build());
    }

    @Scheduled(fixedDelayString = "${api.security.token.revocation-cleanup-interval-ms:60000}")
    @Transactional
    public void removeExpiredRevocations() {
        revokedAccessTokenRepository.deleteByExpiresAtBefore(Instant.now());
    }
}
