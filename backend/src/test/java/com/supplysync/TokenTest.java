package com.supplysync;

import static org.junit.jupiter.api.Assertions.*;

import com.supplysync.exception.ApiException;
import com.supplysync.repo.UserRepo;
import com.supplysync.service.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:tokens;DB_CLOSE_DELAY=-1")
class TokenTest {
    @Autowired TokenService tokens;
    @Autowired UserRepo users;

    @Test
    void refreshTokenWorksOnlyOnce() {
        Long id = users.findAll().get(0).id;
        String raw = tokens.issue(id);
        assertEquals(id, tokens.consume(raw).id);
        assertThrows(ApiException.class, () -> tokens.consume(raw));
    }

    @Test
    void wrongOtpIsRejected() {
        String email = users.findAll().get(0).email;
        tokens.sendOtp(email);
        assertThrows(ApiException.class, () -> tokens.reset(email, "abcdef", "NewPassword@1"));
    }
}
