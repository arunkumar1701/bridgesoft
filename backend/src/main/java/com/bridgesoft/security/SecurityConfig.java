package com.bridgesoft.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AiTokenFilter aiTokenFilter;

    /**
     * AUTH_BYPASS — configurable OAuth bypass for non-production only.
     * When true, a special dev-mode header can be used to skip OAuth verification.
     * NEVER enable this in production (enforced below).
     */
    @Value("${auth.bypass.enabled:false}")
    private boolean authBypassEnabled;

    @Value("${spring.profiles.active:default}")
    private String activeProfile;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter, AiTokenFilter aiTokenFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.aiTokenFilter = aiTokenFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        // Safety guard — bypass must NEVER run in production
        boolean bypassAllowed = authBypassEnabled && !activeProfile.contains("prod");

        if (bypassAllowed) {
            // Logged clearly so it's impossible to miss in non-prod logs
            System.out.println("\n" +
                "╔══════════════════════════════════════════════════════════╗\n" +
                "║  ⚠️  AUTH BYPASS IS ACTIVE — NOT SAFE FOR PRODUCTION ⚠️  ║\n" +
                "║  Set auth.bypass.enabled=false to disable.               ║\n" +
                "╚══════════════════════════════════════════════════════════╝\n"
            );
        }

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers("/").permitAll();
                auth.requestMatchers("/api/auth/**").permitAll();

                // AI protocol endpoints — managed by AiTokenFilter + ADMIN issue
                auth.requestMatchers("/api/ai/tokens/**").hasRole("ADMIN");
                auth.requestMatchers("/api/ai/**").permitAll(); // further guarded by AiTokenFilter

                // If bypass is active allow a dev-only endpoint; never in prod
                if (bypassAllowed) {
                    auth.requestMatchers("/api/auth/dev-bypass").permitAll();
                }

                auth.requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "MODERATOR");
                auth.anyRequest().authenticated();
            })
            // AI token filter runs first, JWT filter second
            .addFilterBefore(aiTokenFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
