package com.techhub.tranminhduong.user;

import com.techhub.tranminhduong.user.repository.UserRepository;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import static org.springframework.http.HttpMethod.*;

@Configuration
class SecurityConfig {
    @Bean PasswordEncoder passwords() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean SecretKeySpec key(@Value("${app.jwt-key}") String secret) {
        byte[] bytes = Base64.getDecoder().decode(secret);
        if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET requires 32 random bytes in Base64");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean JwtEncoder encoder(SecretKeySpec key) {
        return new NimbusJwtEncoder(new com.nimbusds.jose.jwk.source.ImmutableSecret<>(key));
    }

    @Bean JwtDecoder decoder(SecretKeySpec key) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("techhub-user"));
        return decoder;
    }

    @Bean SecurityFilterChain chain(HttpSecurity http, UserRepository users) throws Exception {
        String base = "/api/users";
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(GET, "/actuator/health").permitAll()
                .requestMatchers(POST, base+"/otp", base+"/signup", base+"/signin", base+"/reset-password").permitAll()
                .requestMatchers(base+"/profile", base+"/logout", base+"/change-password").authenticated()
                .requestMatchers(GET, base+"/{id}").authenticated()
                .requestMatchers(base, base+"/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .oauth2ResourceServer(r -> r.jwt(j -> j.jwtAuthenticationConverter(jwt -> {
                var invalid = new InvalidBearerTokenException("Invalid session");
                var u = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(() -> invalid);
                if (u.isLocked() || jwt.getExpiresAt()==null || u.version()!=((Number)jwt.getClaim("ver")).longValue())
                    throw invalid;
                String role = u.isAdmin() ? "ROLE_ADMIN" : "ROLE_USER";
                return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(role)));
            }))).build();
    }
}
