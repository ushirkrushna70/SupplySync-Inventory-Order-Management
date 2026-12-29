package com.supplysync.web;

import com.supplysync.model.*;
import com.supplysync.repo.AuditRepo;
import com.supplysync.security.JwtService;
import com.supplysync.service.TokenService;
import com.supplysync.web.Dto.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class SessionController {
    public record Refresh(@NotBlank String refreshToken) {}
    public record Forgot(@Email @NotBlank String email) {}
    public record Reset(@Email @NotBlank String email, @NotBlank String otp, @Size(min = 8, max = 60) String password) {}

    private final TokenService tokens;
    private final JwtService jwt;
    private final AuditRepo audit;

    public SessionController(TokenService tokens, JwtService jwt, AuditRepo audit) {
        this.tokens = tokens; this.jwt = jwt; this.audit = audit;
    }

    @PostMapping("/api/auth/refresh")
    Session refresh(@Valid @RequestBody Refresh r) {
        User u = tokens.consume(r.refreshToken());
        return new Session(jwt.create(u), tokens.issue(u.id), UserView.of(u));
    }

    @PostMapping("/api/auth/logout")
    void logout(@Valid @RequestBody Refresh r) { tokens.revoke(r.refreshToken()); }

    @PostMapping("/api/auth/forgot")
    void forgot(@Valid @RequestBody Forgot r) { tokens.sendOtp(r.email()); }

    @PostMapping("/api/auth/reset")
    void reset(@Valid @RequestBody Reset r) { tokens.reset(r.email(), r.otp(), r.password()); }

    @GetMapping("/api/users/audit")
    List<AuditLog> audit() { return audit.findTop200ByOrderByIdDesc(); }
}
