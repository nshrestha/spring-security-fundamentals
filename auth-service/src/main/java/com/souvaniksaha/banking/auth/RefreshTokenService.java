package com.souvaniksaha.banking.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Issues and rotates refresh tokens. Each login starts a token family; every refresh marks the presented
 * token as used and issues a new one in the same family. Presenting a used or revoked token revokes the
 * whole family, because it indicates that a token was copied.
 */
@Service
class RefreshTokenService {
    private final RefreshTokenRepository refreshTokens;
    private final UserAccountRepository users;
    private final JwtService jwt;

    RefreshTokenService(RefreshTokenRepository refreshTokens, UserAccountRepository users, JwtService jwt) {
        this.refreshTokens = refreshTokens;
        this.users = users;
        this.jwt = jwt;
    }

    @Transactional
    AuthController.TokenResponse issueNewFamily(UserAccount user) {
        return issue(user, UUID.randomUUID());
    }

    /** Reuse detection commits the family revocation, so the 401 must not roll the transaction back. */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    AuthController.TokenResponse rotate(String presentedToken) {
        Claims claims = parseOrUnauthorized(presentedToken);
        Optional<RefreshToken> stored = findStored(claims);
        if (stored.isEmpty() || !matches(stored.get(), presentedToken)) {
            throw unauthorized();
        }
        RefreshToken current = stored.get();
        Instant now = Instant.now();
        if (current.getUsedAt() != null || current.getRevokedAt() != null) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw unauthorized();
        }
        if (!current.getExpiresAt().isAfter(now)) {
            throw unauthorized();
        }
        current.markUsed(now);
        UserAccount user = users.findById(current.getUserId()).orElseThrow(RefreshTokenService::unauthorized);
        return issue(user, current.getFamilyId());
    }

    /** Idempotent: unknown or malformed tokens are ignored so logout always succeeds from the client's view. */
    @Transactional
    void logout(String presentedToken) {
        Claims claims;
        try {
            claims = jwt.parseRefreshToken(presentedToken);
        } catch (JwtException | IllegalArgumentException ex) {
            return;
        }
        findStored(claims)
                .filter(stored -> matches(stored, presentedToken))
                .ifPresent(stored -> refreshTokens.revokeFamily(stored.getFamilyId(), Instant.now()));
    }

    private AuthController.TokenResponse issue(UserAccount user, UUID familyId) {
        UUID tokenId = UUID.randomUUID();
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(JwtService.REFRESH_TOKEN_SECONDS);
        String refreshToken = jwt.issueRefreshToken(user, tokenId, issuedAt, expiresAt);
        refreshTokens.save(new RefreshToken(tokenId, user.getId(), familyId, sha256(refreshToken), expiresAt, issuedAt));
        return new AuthController.TokenResponse(jwt.issueAccessToken(user), refreshToken);
    }

    private Claims parseOrUnauthorized(String token) {
        try {
            return jwt.parseRefreshToken(token);
        } catch (JwtException | IllegalArgumentException ex) {
            throw unauthorized();
        }
    }

    private Optional<RefreshToken> findStored(Claims claims) {
        UUID tokenId;
        try {
            tokenId = UUID.fromString(claims.getId());
        } catch (IllegalArgumentException | NullPointerException ex) {
            return Optional.empty();
        }
        return refreshTokens.findByIdForUpdate(tokenId);
    }

    private static boolean matches(RefreshToken stored, String presentedToken) {
        byte[] expected = stored.getTokenHash().getBytes(StandardCharsets.US_ASCII);
        byte[] actual = sha256(presentedToken).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
    }
}
