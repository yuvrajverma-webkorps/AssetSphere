package com.assetsphere.security;

import com.assetsphere.admin.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthSessionServiceTest {

    private RefreshTokenRepository refreshTokens;

    private PasswordResetTokenRepository resetTokens;

    private UserRepository users;

    private RoleRepository roles;

    private JwtService jwt;

    private AuthSessionService sessions;

    @BeforeEach
    void setup() {
        refreshTokens = mock(RefreshTokenRepository.class);
        resetTokens = mock(PasswordResetTokenRepository.class);
        users = mock(UserRepository.class);
        roles = mock(RoleRepository.class);
        jwt = mock(JwtService.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        sessions = new AuthSessionService(refreshTokens, resetTokens, users, roles, jwt, encoder);
        ReflectionTestUtils.setField(sessions, "refreshSeconds", 3600L);
    }

    @Test
    void rotatesValidRefreshTokenAndRevokesPreviousToken() {
        UserAccount user = new UserAccount("admin", "admin@example.test", "hash", Set.of("SUPER_ADMIN"));
        RefreshToken old = new RefreshToken(user.getId(), hash("old-refresh"), Instant.now().plusSeconds(600));
        when(refreshTokens.findByTokenHashForUpdate(hash("old-refresh"))).thenReturn(Optional.of(old));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        when(roles.findAllById(any())).thenReturn(List.of());
        when(jwt.generateToken(any(), eq(user.getEmail()), anyCollection(), anyCollection())).thenReturn("access-jwt");

        AuthSessionService.Issued issued = sessions.rotate("old-refresh");

        assertEquals("access-jwt", issued.accessToken());
        assertNotNull(issued.refreshToken());
        assertNotEquals("old-refresh", issued.refreshToken());
        assertNotNull(old.getRevokedAt());
        verify(refreshTokens).save(argThat(token -> token.getUserId().equals(user.getId())
            && token.getTokenHash().equals(hash(issued.refreshToken()))));
    }

    @Test
    void rejectsExpiredRefreshTokenWithoutIssuingAnother() {
        RefreshToken expired = new RefreshToken("user-id", hash("expired"), Instant.now().minusSeconds(1));
        when(refreshTokens.findByTokenHashForUpdate(hash("expired"))).thenReturn(Optional.of(expired));

        assertThrows(IllegalArgumentException.class, () -> sessions.rotate("expired"));
        verify(refreshTokens, never()).save(any(RefreshToken.class));
    }

    private String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
