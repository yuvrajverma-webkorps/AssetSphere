package com.assetsphere.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;

@Aspect
@Component
public class AuditAspect {

    private static final Set<String> SERVICE_MUTATIONS = Set.of("save", "saveRole", "createUser", "updateUserRoles",
        "resetPassword", "updateEmployee", "updateDepartment", "updateCategory", "toggleUser", "toggleEmployee",
        "toggleDepartment", "toggleCategory", "assign", "release", "allocate", "returnAsset", "transition",
        "schedule", "complete", "cancel", "submit", "decide", "receive", "request", "configureDepreciation",
        "markRead", "checkExpiries", "login", "register", "update", "toggle", "rotate", "revoke",
        "revokeAll", "createResetToken", "changePassword");

    private final AuditLogRepository logs;

    public AuditAspect(AuditLogRepository logs) {
        this.logs = logs;
    }

    @Around("@within(org.springframework.stereotype.Service)")
    public Object recordServiceMutation(ProceedingJoinPoint join)
        throws Throwable {
        Object result = join.proceed();
        if (!SERVICE_MUTATIONS.contains(join.getSignature().getName()) || isApiRequest()) return result;
        record(join.getSignature().getName(),
            join.getSignature().getDeclaringType().getSimpleName(),
            result,
            join.getArgs());
        return result;
    }

    @Around("@within(org.springframework.web.bind.annotation.RestController)")
    public Object recordApiMutation(ProceedingJoinPoint join)
        throws Throwable {
        Object result = join.proceed();
        HttpServletRequest request = request();
        if (request == null || !Set.of("POST", "PUT", "PATCH", "DELETE").contains(request.getMethod())) return result;
        String path = request.getRequestURI();
        if (path.equals("/api/v1/auth/login") || path.equals("/api/v1/auth/refresh") || path.equals(
            "/api/v1/auth/forgot-password")) return result;
        record(request.getMethod() + " " + join.getSignature().getName(),
            join.getTarget().getClass().getSimpleName(),
            result,
            join.getArgs());
        return result;
    }

    private void record(String action, String type, Object result, Object[] args) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth == null || !auth.isAuthenticated() ? "system" : auth.getName();
        String entityId = read(result, "getId", "getName", "getAssetTag", "getEmployeeNumber", "id");
        Object payload = readObject(result, "data");
        if (entityId.isBlank()) entityId = read(payload, "getId", "getName", "getAssetTag", "getEmployeeNumber", "id");
        if (entityId.isBlank())
            entityId = Arrays.stream(args).filter(Number.class::isInstance).map(String::valueOf).findFirst().orElse("");
        if (entityId.isBlank())
            entityId = Arrays.stream(args).filter(String.class::isInstance).map(String.class::cast).findFirst().orElse(
                "");
        logs.save(new AuditLog(actor, action, type, entityId));
    }

    private boolean isApiRequest() {
        HttpServletRequest request = request();
        return request != null && request.getRequestURI().startsWith("/api/");
    }

    private HttpServletRequest request() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)
            return attributes.getRequest();
        return null;
    }

    private String read(Object value, String... accessors) {
        Object found = readObject(value, accessors);
        return found == null ? "" : String.valueOf(found);
    }

    private Object readObject(Object value, String... accessors) {
        if (value == null) return null;
        for (String accessor : accessors)
            try {
                Method method = value.getClass().getMethod(accessor);
                Object found = method.invoke(value);
                if (found != null && !found.getClass().getName().startsWith("java.util.")) return found;
            } catch (ReflectiveOperationException ignored) {
            }
        return null;
    }
}
