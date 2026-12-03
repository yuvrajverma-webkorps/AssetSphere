package com.assetsphere.security;

import com.assetsphere.admin.Role;
import com.assetsphere.admin.RoleRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwt;

    private final UserRepository users;

    private final RoleRepository roles;

    public JwtAuthenticationFilter(JwtService jwt, UserRepository users, RoleRepository roles) {
        this.jwt = jwt;
        this.users = users;
        this.roles = roles;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest r) {
        String p = r.getServletPath();
        return (p.startsWith("/api/v1/auth/") && (HttpMethod.POST.matches(r.getMethod()))) || p.equals("/login") || p.equals(
            "/register") || p.startsWith("/css/") || p.startsWith("/js/") || p.equals("/error") || p.equals(
            "/actuator/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        String h = request.getHeader("Authorization");
        String token = h != null && h.startsWith("Bearer ") ? h.substring(7) : null;
        if (token == null && request.getCookies() != null) for (Cookie c : request.getCookies())
            if ("ASSETSPHERE_TOKEN".equals(c.getName())) {
                token = c.getValue();
                break;
            }
        if (token != null) try {
            Claims claims = jwt.extractAllClaims(token);
            String id = claims.getSubject(), role = claims.get("role", String.class);
            if (id == null || role == null) throw new IllegalArgumentException("Required claims missing");
            UserAccount user = users.findById(id).filter(UserAccount::isActive).orElseThrow(() -> new IllegalArgumentException(
                "Account disabled"));
            List<Role> assigned = roles.findAllById(user.getRoles());
            var authorities = new java.util.ArrayList<SimpleGrantedAuthority>();
            user.getRoles().forEach(r -> authorities.add(new SimpleGrantedAuthority("ROLE_" + r)));
            assigned.stream().flatMap(r -> r.getPermissions().stream()).distinct().forEach(p -> authorities.add(new SimpleGrantedAuthority(
                "PERM_" + p)));
            var auth = new UsernamePasswordAuthenticationToken(id, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            if (request.getRequestURI().startsWith("/api/")) {
                response.setStatus(401);
                response.setContentType("application/json");
                response.getWriter().write("{\"success\":false,\"message\":\"Invalid or expired JWT token\"}");
            } else {
                response.addHeader("Set-Cookie", "ASSETSPHERE_TOKEN=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
                response.sendRedirect("/login?expired");
            }
            return;
        }
        chain.doFilter(request, response);
    }
}
