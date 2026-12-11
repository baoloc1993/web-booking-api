package com.example.booking.v2;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

// Vòng 14 (AC-54) — CMS v2 dùng CHUNG tài khoản admin của v1 (Authority chốt, không tạo mật khẩu
// thứ hai): chuỗi lọc này tự xác thực bằng UserDetailsService đã có sẵn trong AdminSecurityConfig,
// KHÔNG sửa AdminSecurityConfig. Backend chặn /api/v2/admin/** — không tin frontend.
// CORS khai inline vì thêm một bean CorsConfigurationSource thứ hai sẽ làm chuỗi v1 mơ hồ khi inject
// theo kiểu (DECISIONS.md 2026-09-19 pha I).
@Configuration
public class V2SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain v2AdminFilterChain(HttpSecurity http,
                                                  @Value("${app.cors.allowed-origin}") String allowedOrigin) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(allowedOrigin));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("*"));

        http
                .securityMatcher("/api/v2/admin/**")
                .cors(c -> c.configurationSource(req -> cors))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/api/v2/admin/**").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(basic -> {});
        return http.build();
    }
}
