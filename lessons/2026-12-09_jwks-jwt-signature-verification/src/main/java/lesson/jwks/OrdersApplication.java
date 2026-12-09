package lesson.jwks;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class OrdersApplication {
}

@RestController
class OrdersController {
    @GetMapping("/orders")
    String orders(@AuthenticationPrincipal Jwt token) {
        return "orders for " + token.getSubject();
    }
}
