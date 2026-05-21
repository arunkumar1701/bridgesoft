package com.bridgesoft.security;

import com.bridgesoft.entity.AiAccessToken;
import com.bridgesoft.repository.AiAccessTokenRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Validates X-AI-Token requests for the /api/ai/** endpoints.
 * This filter runs before the JWT filter but only acts on requests
 * that carry the X-AI-Token header — human JWT traffic is unaffected.
 */
@Component
public class AiTokenFilter extends OncePerRequestFilter {

    private final AiAccessTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public AiTokenFilter(AiAccessTokenRepository tokenRepository, PasswordEncoder passwordEncoder) {
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String rawToken = request.getHeader("X-AI-Token");

        if (rawToken == null || rawToken.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Tokens are prefixed with "ai_" for quick identification
        if (!rawToken.startsWith("ai_")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"response\":\"Invalid AI token format\",\"status\":\"ERROR\",\"riskLevel\":\"HIGH\",\"errorCode\":\"INVALID_AI_TOKEN_FORMAT\"}");
            return;
        }

        // Look up active tokens by prefix (clientId embedded in DB)
        // We verify against ALL active tokens using bcrypt comparison
        List<AiAccessToken> candidates = tokenRepository.findAll().stream()
            .filter(AiAccessToken::isActive)
            .filter(t -> !t.isExpired())
            .toList();

        AiAccessToken matched = null;
        for (AiAccessToken candidate : candidates) {
            if (passwordEncoder.matches(rawToken, candidate.getTokenHash())) {
                matched = candidate;
                break;
            }
        }

        if (matched == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"response\":\"Invalid or expired AI token\",\"status\":\"ERROR\",\"riskLevel\":\"HIGH\",\"errorCode\":\"INVALID_OR_EXPIRED_AI_TOKEN\"}");
            return;
        }

        // Update last used
        matched.setLastUsedAt(LocalDateTime.now());
        tokenRepository.save(matched);

        // Build authorities from scopes
        List<SimpleGrantedAuthority> authorities = Arrays.stream(matched.getScopes().split(","))
            .map(s -> new SimpleGrantedAuthority("AI_SCOPE_" + s.trim().toUpperCase().replace(":", "_")))
            .collect(Collectors.toList());
        authorities.add(new SimpleGrantedAuthority("ROLE_AI"));

        UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken("ai-client:" + matched.getClientId(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Only run for /api/ai/** routes
        return !request.getRequestURI().startsWith("/api/ai/");
    }
}
