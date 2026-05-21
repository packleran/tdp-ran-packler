package com.att.tdp.issueflow.security;

import com.att.tdp.issueflow.entity.RevokedToken;
import com.att.tdp.issueflow.repository.RevokedTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Profile("test")
@RequiredArgsConstructor
public class DbTokenDenylistService implements TokenDenylistService {

    private final RevokedTokenRepository revokedTokenRepository;

    @Override
    public void revoke(String tokenId, long ttlMillis) {
        RevokedToken revoked = new RevokedToken();
        revoked.setToken(tokenId);
        revoked.setRevokedAt(LocalDateTime.now());
        revoked.setExpiresAt(LocalDateTime.now().plusNanos(ttlMillis * 1_000_000L));
        revokedTokenRepository.save(revoked);
    }

    @Override
    public boolean isRevoked(String tokenId) {
        return revokedTokenRepository.existsByTokenAndExpiresAtAfter(tokenId, LocalDateTime.now());
    }
}
