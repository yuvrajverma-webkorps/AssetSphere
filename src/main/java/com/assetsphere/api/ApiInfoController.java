package com.assetsphere.api;

import com.assetsphere.api.dto.ApiResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
public class ApiInfoController {

    private static final Pattern PATH_VARIABLE = Pattern.compile("\\{([^}:]+)(?::[^}]+)?}");

    private final DataSource dataSource;

    private final ObjectProvider<RequestMappingHandlerMapping> mappings;

    public ApiInfoController(DataSource dataSource, ObjectProvider<RequestMappingHandlerMapping> mappings) {
        this.dataSource = dataSource;
        this.mappings = mappings;
    }

    @GetMapping("/api/v1/health")
    public ResponseEntity<ApiResponse<?>> health() {
        try (var connection = dataSource.getConnection(); var query = connection.prepareStatement("SELECT 1")) {
            query.execute();
            return ResponseEntity.ok(ApiResponse.ok("Webkorps AssetSphere is healthy",
                Map.of("status", "UP", "database", "UP", "time", Instant.now())));
        } catch (Exception e) {
            ApiResponse<Map<String, Object>> body = new ApiResponse<>(false,
                "Webkorps AssetSphere database is unavailable",
                Map.of("status", "DEGRADED", "database", "DOWN", "time", Instant.now()), Instant.now());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }

    @GetMapping(value = "/api/openapi.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> openApi() {
        Map<String, Map<String, Object>> paths = new TreeMap<>();
        mappings.getObject().getHandlerMethods().forEach((mapping, handler) -> addRoutes(paths, mapping, handler));
        return Map.of("openapi", "3.0.3",
            "info", Map.of("title", "Webkorps AssetSphere API", "version", "1.0.0",
                "description", "JWT-secured asset inventory, administration and lifecycle API"),
            "servers", List.of(Map.of("url", "/")),
            "paths", paths,
            "components", Map.of("securitySchemes", Map.of("BearerAuth",
                Map.of("type", "http", "scheme", "bearer", "bearerFormat", "JWT"))));
    }

    private void addRoutes(Map<String, Map<String, Object>> paths, RequestMappingInfo mapping, HandlerMethod handler) {
        Set<String> patterns = mapping.getPatternValues();
        Set<RequestMethod> methods = mapping.getMethodsCondition().getMethods();
        if (methods.isEmpty()) return;
        for (String originalPath : patterns) {
            if (!originalPath.startsWith("/api/v1/") && !originalPath.startsWith("/export/")) continue;
            String path = PATH_VARIABLE.matcher(originalPath).replaceAll("{$1}");
            Map<String, Object> operations = paths.computeIfAbsent(path, ignored -> new LinkedHashMap<>());
            for (RequestMethod httpMethod : methods) {
                operations.put(httpMethod.name().toLowerCase(Locale.ROOT),
                    operation(handler.getMethod(), path, httpMethod));
            }
        }
    }

    private Map<String, Object> operation(Method method, String path, RequestMethod httpMethod) {
        Map<String, Object> operation = new LinkedHashMap<>();
        operation.put("operationId",
            method.getDeclaringClass().getSimpleName() + "_" + method.getName() + "_" + httpMethod.name().toLowerCase(
                Locale.ROOT) + "_" + path.replaceAll("[^A-Za-z0-9]+", "_"));
        operation.put("summary", humanize(method.getName()));
        List<Map<String, Object>> parameters = new ArrayList<>();
        Matcher matcher = PATH_VARIABLE.matcher(path);
        while (matcher.find()) parameters.add(Map.of("name", matcher.group(1), "in", "path", "required", true,
            "schema", Map.of("type", "string")));
        if (!parameters.isEmpty()) operation.put("parameters", parameters);
        boolean acceptsBody = Arrays.stream(method.getParameters()).anyMatch(parameter -> parameter.isAnnotationPresent(
            RequestBody.class));
        if (acceptsBody && Set.of(RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH).contains(httpMethod)) {
            operation.put("requestBody", Map.of("required", true, "content", Map.of("application/json",
                Map.of("schema", Map.of("type", "object")))));
        }
        operation.put("responses", Map.of(
            "200", Map.of("description", "Request completed"),
            "400", Map.of("description", "Validation or business-rule error"),
            "401", Map.of("description", "JWT authentication required"),
            "403", Map.of("description", "Insufficient role or permission"),
            "404", Map.of("description", "Resource not found")));
        if (!isPublic(path, httpMethod)) operation.put("security", List.of(Map.of("BearerAuth", List.of())));
        return operation;
    }

    private boolean isPublic(String path, RequestMethod method) {
        if (path.equals("/api/v1/health") || path.equals("/api/v1/csrf")) return true;
        if (!path.startsWith("/api/v1/auth/")) return false;
        return Set.of("login", "register", "refresh", "logout", "forgot-password", "reset-password")
            .stream().anyMatch(name -> path.endsWith("/" + name));
    }

    private String humanize(String name) {
        String words = name.replaceAll("([a-z])([A-Z])", "$1 $2");
        return words.isEmpty() ? words : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}
