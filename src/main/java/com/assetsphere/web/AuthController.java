package com.assetsphere.web;

import com.assetsphere.security.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService auth;

    private final AuthSessionService sessions;

    private final UserRepository users;

    private final com.assetsphere.admin.RoleRepository roles;
    @Value("${application.security.jwt.expiration:86400000}")
    private long accessMillis;
    @Value("${application.security.jwt.refresh-expiration:2592000}")
    private long refreshSeconds;

    public AuthController(AuthService auth,
                          AuthSessionService sessions,
                          UserRepository users,
                          com.assetsphere.admin.RoleRepository roles) {
        this.auth = auth;
        this.sessions = sessions;
        this.users = users;
        this.roles = roles;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequest request, HttpServletRequest servlet) {
        try {
            String access = auth.login(request.username().trim(), request.password());
            UserAccount user = users.findByUsername(request.username().trim()).orElseThrow();
            return issued(access, sessions.issueRefresh(user.getId()), servlet, HttpStatus.OK);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success",
                false,
                "message",
                "Invalid username or password"));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegistrationForm form, HttpServletRequest servlet) {
        String access = auth.register(form);
        UserAccount user = users.findByUsername(form.getUsername().trim()).orElseThrow();
        return issued(access, sessions.issueRefresh(user.getId()), servlet, HttpStatus.CREATED);
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody(required = false) RefreshRequest request,
                                     @CookieValue(value = "ASSETSPHERE_REFRESH", required = false) String cookie,
                                     HttpServletRequest servlet) {
        String token = request != null && request.refreshToken() != null ? request.refreshToken() : cookie;
        try {
            AuthSessionService.Issued pair = sessions.rotate(token);
            return issued(pair.accessToken(), pair.refreshToken(), servlet, HttpStatus.OK);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success",
                false,
                "message",
                ex.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequest request,
                                       @CookieValue(value = "ASSETSPHERE_REFRESH", required = false) String cookie) {
        sessions.revoke(request != null && request.refreshToken() != null ? request.refreshToken() : cookie);
        return ResponseEntity.noContent().header("Set-Cookie", clearAccess().toString())
            .header("Set-Cookie", clearRefresh().toString()).build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgot(@RequestBody @Valid ForgotRequest request) {
        AuthSessionService.ResetInitiation reset = sessions.createResetToken(request.email().trim());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", reset.message());
        if (reset.developmentToken() != null) {
            result.put("developmentOnlyResetToken", reset.developmentToken());
            result.put("expiresInMinutes", 30);
        }
        return ResponseEntity.accepted().body(result);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> reset(@RequestBody @Valid ResetRequest request) {
        sessions.resetPassword(request.token(), request.password());
        return ResponseEntity.ok(Map.of("success", true, "message", "Password reset successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        UserAccount user = users.findById(authentication.getName()).orElseThrow();
        var permissions = roles.findAllById(user.getRoles()).stream().flatMap(role -> role.getPermissions().stream()).collect(
            java.util.stream.Collectors.toSet());
        return ResponseEntity.ok(Map.of("id",
            user.getId(),
            "username",
            user.getUsername(),
            "email",
            user.getEmail(),
            "roles",
            user.getRoles(),
            "permissions",
            permissions,
            "active",
            user.isActive()));
    }

    @PutMapping("/change-password")
    public ResponseEntity<Void> change(@RequestBody @Valid ChangePasswordRequest request,
                                       Authentication authentication) {
        sessions.changePassword(authentication.getName(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().header("Set-Cookie", clearAccess().toString())
            .header("Set-Cookie", clearRefresh().toString()).build();
    }

    private ResponseEntity<Map<String, Object>> issued(String access, String refresh, HttpServletRequest request,
                                                       HttpStatus status) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("accessToken", access);
        body.put("refreshToken", refresh);
        body.put("tokenType", "Bearer");
        body.put("expiresInSeconds", accessMillis / 1000);
        return ResponseEntity.status(status).header("Set-Cookie", accessCookie(access, request).toString())
            .header("Set-Cookie", refreshCookie(refresh, request).toString()).body(body);
    }

    private ResponseCookie accessCookie(String token, HttpServletRequest request) {
        return ResponseCookie.from("ASSETSPHERE_TOKEN", token).httpOnly(true).secure(request.isSecure())
            .sameSite("Strict").path("/").maxAge(Duration.ofMillis(accessMillis)).build();
    }

    private ResponseCookie refreshCookie(String token, HttpServletRequest request) {
        return ResponseCookie.from("ASSETSPHERE_REFRESH", token).httpOnly(true).secure(request.isSecure())
            .sameSite("Strict").path("/api/v1/auth").maxAge(Duration.ofSeconds(refreshSeconds)).build();
    }

    private ResponseCookie clearAccess() {
        return ResponseCookie.from("ASSETSPHERE_TOKEN",
            "").httpOnly(true).sameSite("Strict").path("/").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie clearRefresh() {
        return ResponseCookie.from("ASSETSPHERE_REFRESH",
            "").httpOnly(true).sameSite("Strict").path("/api/v1/auth").maxAge(Duration.ZERO).build();
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {

    }

    public record RefreshRequest(String refreshToken) {

    }

    public record ForgotRequest(@NotBlank @Email String email) {

    }

    public record ResetRequest(@NotBlank String token, @NotBlank @Size(min = 12, max = 100) String password) {

    }

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 12, max = 100) String newPassword) {

    }
}
