package com.assetsphere.security;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void signsRideNowCompatibleSubjectEmailRoleAndExpiryClaims() {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service,
            "secretKey",
            "QXNzZXRTcGhlcmUtZGV2ZWxvcG1lbnQtc2VjcmV0LXNpZ25pbmcta2V5LTEyMzQ1Njc4OTA=");
        ReflectionTestUtils.setField(service, "expiration", 60000L);
        UUID id = UUID.randomUUID();
        String token = service.generateToken(id,
            "it@example.test",
            List.of("IT_ADMIN", "ASSET_MANAGER"),
            List.of("ASSET_WRITE"));
        var claims = service.extractAllClaims(token);
        assertEquals(id.toString(), claims.getSubject());
        assertEquals("it@example.test", claims.get("email"));
        assertEquals("IT_ADMIN", claims.get("role"));
        assertTrue(claims.getExpiration().after(new java.util.Date()));
        assertTrue(((List<?>) claims.get("roles")).contains("ASSET_MANAGER"));
    }
}
