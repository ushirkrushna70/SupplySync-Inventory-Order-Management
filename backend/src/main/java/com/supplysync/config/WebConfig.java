package com.supplysync.config;

import com.supplysync.model.AuditLog;
import com.supplysync.repo.AuditRepo;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.security.*;
import jakarta.servlet.http.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

/** Audit log, login rate limit (per instance) and Swagger setup. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuditRepo audit;
    private final Map<String, int[]> hits = new ConcurrentHashMap<>();
    private volatile long window;

    public WebConfig(AuditRepo audit) { this.audit = audit; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
                long minute = System.currentTimeMillis() / 60_000;
                if (minute != window) { window = minute; hits.clear(); }
                int[] count = hits.computeIfAbsent(req.getRemoteAddr(), k -> new int[1]);
                synchronized (count) {
                    if (++count[0] <= 30) return true;
                }
                res.setStatus(429);
                res.setContentType("application/json");
                res.getWriter().write("{\"message\":\"Too many requests. Wait a minute\"}");
                return false;
            }
        }).addPathPatterns("/api/auth/**");

        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
                if (req.getMethod().equals("GET")) return;
                var auth = SecurityContextHolder.getContext().getAuthentication();
                AuditLog a = new AuditLog();
                a.userId = auth != null && auth.getPrincipal() instanceof Long id ? id : null;
                a.action = req.getMethod() + " " + req.getRequestURI();
                a.status = res.getStatus();
                audit.save(a);
            }
        }).addPathPatterns("/api/**");
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
            .components(new Components().addSecuritySchemes("bearer",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
