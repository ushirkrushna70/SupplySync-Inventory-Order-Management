package com.supplysync.notify;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Consumes order events and keeps the latest 100 alerts in memory. */
@SpringBootApplication
@RestController
public class NotificationApplication {
    public record Alert(String message, Instant receivedAt) {}

    private final Deque<Alert> alerts = new ArrayDeque<>();
    private final String secret;

    public NotificationApplication(@Value("${app.jwt.secret}") String secret) { this.secret = secret; }

    public static void main(String[] args) { SpringApplication.run(NotificationApplication.class, args); }

    @KafkaListener(topics = "order-events")
    public void onOrderEvent(String event) {
        synchronized (alerts) {
            alerts.addFirst(new Alert(event, Instant.now()));
            if (alerts.size() > 100) alerts.removeLast();
        }
    }

    @GetMapping("/api/notifications")
    public List<Alert> list(@RequestHeader(value = "Authorization", defaultValue = "") String header) {
        try {
            var key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            Jwts.parser().verifyWith(key).build().parseSignedClaims(header.replaceFirst("^Bearer ", ""));
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        synchronized (alerts) { return List.copyOf(alerts); }
    }
}
