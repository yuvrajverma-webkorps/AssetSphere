package com.assetsphere.security;

import com.assetsphere.admin.RoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthSessionService {

    private final RefreshTokenRepository refreshTokens;

    private final PasswordResetTokenRepository resetTokens;

    private final UserRepository users;

    private final RoleRepository roles;

    private final JwtService jwt;

    private final PasswordEncoder encoder;

    private final SecureRandom random = new SecureRandom();
    @Value("${application.security.jwt.refresh-expiration:2592000}")
    private long refreshSeconds;
    @Value("${application.security.password-reset-expose-token:false}")
    private boolean exposeResetToken;

    public AuthSessionService(RefreshTokenRepository refreshTokens, PasswordResetTokenRepository resetTokens,
                              UserRepository users, RoleRepository roles, JwtService jwt, PasswordEncoder encoder) {
        this.refreshTokens = refreshTokens;
        this.resetTokens = resetTokens;
        this.users = users;
        this.roles = roles;
        this.jwt = jwt;
        this.encoder = encoder;
    }

    @Transactional
    public String issueRefresh(String userId) {
        String raw = randomToken();
        refreshTokens.save(new RefreshToken(userId, hash(raw), Instant.now().plusSeconds(refreshSeconds)));
        return raw;
    }

    @Transactional
    public Issued rotate(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Refresh token is required");
        RefreshToken old = refreshTokens.findByTokenHashForUpdate(hash(raw))
            .orElseThrow(() -> new IllegalArgumentException("Refresh token is invalid"));
        if (old.getRevokedAt() != null || old.getExpiresAt().isBefore(Instant.now()))
            throw new IllegalArgumentException("Refresh token is expired or revoked");
        UserAccount user = users.findById(old.getUserId()).filter(UserAccount::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Account is inactive"));
        String fresh = randomToken(), freshHash = hash(fresh);
        old.revoke(freshHash);
        refreshTokens.save(new RefreshToken(user.getId(), freshHash, Instant.now().plusSeconds(refreshSeconds)));
        String access = jwt.generateToken(UUID.fromString(user.getId()), user.getEmail(), user.getRoles(),
            roles.findAllById(user.getRoles()).stream().flatMap(r -> r.getPermissions().stream()).collect(Collectors.toSet()));
        return new Issued(access, fresh);
    }

    @Transactional
    public void revoke(String raw) {
        if (raw == null || raw.isBlank()) return;
        refreshTokens.findByTokenHash(hash(raw)).ifPresent(token -> {
            if (token.getRevokedAt() == null) token.revoke(null);
        });
    }

    @Transactional
    public void revokeAll(String userId) {
        refreshTokens.findByUserIdAndRevokedAtIsNull(userId).forEach(token -> token.revoke(null));
    }

    @Transactional
    public ResetInitiation createResetToken(String email) {
        String raw = null;
        Optional<UserAccount> account = users.findByEmailIgnoreCase(email).filter(UserAccount::isActive);
        if (account.isPresent()) {
            raw = randomToken();
            resetTokens.save(new PasswordResetToken(account.get().getId(),
                hash(raw),
                Instant.now().plus(Duration.ofMinutes(30))));
        }
        return new ResetInitiation("If the account exists, password reset instructions will be sent.",
            exposeResetToken ? raw : null);
    }

    @Transactional
    public void resetPassword(String raw, String newPassword) {
        if (raw == null || raw.isBlank() || newPassword == null || newPassword.length() < 12)
            throw new IllegalArgumentException("A valid reset token and a 12-character password are required");
        PasswordResetToken token = resetTokens.findByTokenHash(hash(raw))
            .orElseThrow(() -> new IllegalArgumentException("Reset token is invalid"));
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now()))
            throw new IllegalArgumentException("Reset token is expired or already used");
        UserAccount user = users.findById(token.getUserId()).orElseThrow();
        user.setPasswordHash(encoder.encode(newPassword));
        users.save(user);
        token.use();
        revokeAll(user.getId());
    }

    @Transactional
    public void changePassword(String id, String current, String next) {
        UserAccount user = users.findById(id).orElseThrow();
        if (!encoder.matches(current, user.getPasswordHash()))
            throw new IllegalArgumentException("Current password is incorrect");
        if (next == null || next.length() < 12)
            throw new IllegalArgumentException("New password must have at least 12 characters");
        user.setPasswordHash(encoder.encode(next));
        users.save(user);
        revokeAll(id);
    }

    private String randomToken() {
        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public record Issued(String accessToken, String refreshToken) {

    }

    public record ResetInitiation(String message, String developmentToken) {

    }
}
