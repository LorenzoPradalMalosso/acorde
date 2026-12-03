package br.com.acorde.auth.controller;

import br.com.acorde.auth.dto.AuthProfile;
import br.com.acorde.auth.dto.BrowserSession;
import br.com.acorde.auth.dto.LoginRequest;
import br.com.acorde.auth.dto.LoginResponse;
import br.com.acorde.auth.service.AuthenticationService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {
    private final AuthenticationService authentication;

    public AuthenticationController(AuthenticationService authentication) {
        this.authentication = authentication;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authentication.login(request);
    }

    @PostMapping("/web/login")
    public BrowserSession browserLogin(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest,
                                       HttpServletResponse response) {
        LoginResponse login = authentication.login(request);
        response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie(httpRequest, login.accessToken(),
                Duration.between(Instant.now(), login.expiresAt())).toString());
        return new BrowserSession(login.expiresAt(), login.profile());
    }

    @GetMapping("/web/session")
    @PreAuthorize("isAuthenticated()")
    public BrowserSession browserSession(@AuthenticationPrincipal Jwt jwt) {
        return new BrowserSession(jwt.getExpiresAt(), authentication.profile(jwt));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public AuthProfile me(@AuthenticationPrincipal Jwt jwt) {
        return authentication.profile(jwt);
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request, HttpServletResponse response) {
        authentication.logout(jwt);
        response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie(request, "", Duration.ZERO).toString());
    }

    private ResponseCookie sessionCookie(HttpServletRequest request, String value, Duration maxAge) {
        String host = request.getServerName();
        boolean local = host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1") || host.equals("::1");
        return ResponseCookie.from("acorde_session", value).httpOnly(true).secure(!local)
                .sameSite("Strict").path("/api").maxAge(maxAge).build();
    }
}
