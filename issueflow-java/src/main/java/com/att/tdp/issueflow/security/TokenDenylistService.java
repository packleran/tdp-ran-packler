package com.att.tdp.issueflow.security;

public interface TokenDenylistService {
    void revoke(String tokenId, long ttlMillis);
    boolean isRevoked(String tokenId);
}
