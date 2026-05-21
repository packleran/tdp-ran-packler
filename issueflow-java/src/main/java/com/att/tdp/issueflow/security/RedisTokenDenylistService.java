package com.att.tdp.issueflow.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@Profile("!test")
@RequiredArgsConstructor
public class RedisTokenDenylistService implements TokenDenylistService {

    private static final String PREFIX = "revoked:jti:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void revoke(String tokenId, long ttlMillis) {
        redisTemplate.opsForValue().set(PREFIX + tokenId, "1", ttlMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public boolean isRevoked(String tokenId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + tokenId));
    }
}
