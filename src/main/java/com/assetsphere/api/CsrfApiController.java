package com.assetsphere.api;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class CsrfApiController {

    @GetMapping("/api/v1/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName",
            token.getHeaderName(),
            "parameterName",
            token.getParameterName(),
            "token",
            token.getToken());
    }
}
