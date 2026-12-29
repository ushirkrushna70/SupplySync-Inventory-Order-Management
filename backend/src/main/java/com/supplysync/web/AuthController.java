package com.supplysync.web;

import com.supplysync.exception.ApiException;
import com.supplysync.model.*;
import com.supplysync.repo.UserRepo;
import com.supplysync.security.JwtService;
import com.supplysync.service.TokenService;
import com.supplysync.web.Dto.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class AuthController {
    private final UserRepo users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final TokenService tokens;

    public AuthController(UserRepo users, PasswordEncoder encoder, JwtService jwt, TokenService tokens) {
        this.tokens = tokens;
        this.users = users; this.encoder = encoder; this.jwt = jwt;
    }

    @PostMapping("/auth/register")
    Session register(@Valid @RequestBody Register r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw ApiException.bad("Email already registered");
        User u = new User();
        u.name = r.name(); u.email = email; u.password = encoder.encode(r.password());
        users.save(u);
        return new Session(jwt.create(u), tokens.issue(u.id), UserView.of(u));
    }

    @PostMapping("/auth/login")
    Session login(@Valid @RequestBody Login r) {
        User u = users.findByEmail(r.email().trim().toLowerCase())
            .filter(x -> x.enabled && encoder.matches(r.password(), x.password))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return new Session(jwt.create(u), tokens.issue(u.id), UserView.of(u));
    }

    @GetMapping("/users")
    List<UserView> all() { return users.findAll().stream().map(UserView::of).toList(); }

    @PostMapping("/users/{id}/role/{role}") @Transactional
    public void role(@AuthenticationPrincipal Long me, @PathVariable Long id, @PathVariable Role role) {
        if (id.equals(me)) throw ApiException.bad("You cannot change your own role");
        users.findById(id).orElseThrow(() -> ApiException.notFound("User not found")).role = role;
    }

    @PostMapping("/users/{id}/toggle") @Transactional
    public void toggle(@AuthenticationPrincipal Long me, @PathVariable Long id) {
        if (id.equals(me)) throw ApiException.bad("You cannot disable yourself");
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        u.enabled = !u.enabled;
    }
}
