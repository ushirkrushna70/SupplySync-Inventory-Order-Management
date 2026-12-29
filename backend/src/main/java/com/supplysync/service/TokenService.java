package com.supplysync.service;

import com.supplysync.exception.ApiException;
import com.supplysync.model.*;
import com.supplysync.repo.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.HexFormat;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Rotating refresh tokens and OTP based password reset. */
@Service
public class TokenService {
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    private final SecureRandom random = new SecureRandom();
    private final RefreshTokenRepo tokens;
    private final OtpRepo otps;
    private final UserRepo users;
    private final PasswordEncoder encoder;
    private final ObjectProvider<JavaMailSender> mail;
    private final boolean logOtp;

    public TokenService(RefreshTokenRepo tokens, OtpRepo otps, UserRepo users, PasswordEncoder encoder,
                        ObjectProvider<JavaMailSender> mail, @Value("${app.otp.log}") boolean logOtp) {
        this.tokens = tokens; this.otps = otps; this.users = users;
        this.encoder = encoder; this.mail = mail; this.logOtp = logOtp;
    }

    @Transactional
    public String issue(Long userId) {
        String raw = UUID.randomUUID().toString() + UUID.randomUUID();
        RefreshToken t = new RefreshToken();
        t.tokenHash = hash(raw); t.userId = userId; t.expiresAt = Instant.now().plus(Duration.ofDays(7));
        tokens.save(t);
        return raw;
    }

    /** A refresh token works only once. */
    @Transactional
    public User consume(String raw) {
        RefreshToken t = tokens.lockByHash(hash(raw)).orElseThrow(TokenService::expired);
        tokens.delete(t);
        if (t.expiresAt.isBefore(Instant.now())) throw expired();
        return users.findById(t.userId).filter(u -> u.enabled).orElseThrow(TokenService::expired);
    }

    @Transactional
    public void revoke(String raw) { tokens.lockByHash(hash(raw)).ifPresent(tokens::delete); }

    @Transactional
    public void revokeAll(Long userId) { tokens.deleteByUserId(userId); }

    @Transactional
    public void sendOtp(String email) {
        String key = email.trim().toLowerCase();
        if (users.findByEmail(key).isEmpty()) return; // do not reveal which emails exist
        Otp o = otps.findById(key).orElseGet(Otp::new);
        if (o.sentAt != null && o.sentAt.isAfter(Instant.now().minusSeconds(60))) return;
        String code = String.format("%06d", random.nextInt(1_000_000));
        o.email = key; o.codeHash = encoder.encode(code); o.attempts = 0;
        o.sentAt = Instant.now(); o.expiresAt = Instant.now().plus(Duration.ofMinutes(10));
        otps.save(o);
        JavaMailSender sender = mail.getIfAvailable();
        if (sender != null) {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setTo(key); m.setSubject("Password reset OTP"); m.setText("Your OTP is " + code + ". Valid for 10 minutes.");
            try { sender.send(m); } catch (RuntimeException e) { log.error("Could not send OTP mail", e); }
        } else if (logOtp) {
            log.warn("DEV ONLY - OTP for {} is {}", key, code);
        }
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void reset(String email, String code, String password) {
        String key = email.trim().toLowerCase();
        Otp o = otps.findById(key).orElseThrow(() -> ApiException.bad("Invalid or expired OTP"));
        if (o.expiresAt.isBefore(Instant.now()) || o.attempts >= 5) throw ApiException.bad("Invalid or expired OTP");
        if (!encoder.matches(code, o.codeHash)) { o.attempts++; throw ApiException.bad("Invalid or expired OTP"); }
        User u = users.findByEmail(key).orElseThrow();
        u.password = encoder.encode(password);
        tokens.deleteByUserId(u.id);
        otps.delete(o);
    }

    private static ApiException expired() { return new ApiException(HttpStatus.UNAUTHORIZED, "Session expired, login again"); }

    private static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
