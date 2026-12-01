package com.mathbank.common.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // 향후 Thymeleaf hidden 필드 방식으로 활성화 예정
        http.csrf(csrf -> csrf.disable());

        // 체험용 계정(STUDENT)은 조회와 시험지 생성만 가능하고, 나머지 변경 요청은 기본적으로 ADMIN만 허용한다.
        http.authorizeHttpRequests(auth -> auth
                // 403/404 등 에러 페이지 렌더링이 권한 검사에 다시 막히지 않도록 허용
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/auth/login", "/css/**", "/js/**", "/images/**").permitAll()
                // GET이지만 등록·수정 화면이거나 AI를 호출하는 경로
                .requestMatchers(
                        "/llm/**",
                        "/problem/new", "/problem/generate/**", "/problem/*/edit",
                        "/attempt/students/new", "/attempt/students/*/edit",
                        "/attempt/students/*/record/**"
                ).hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/examsheet/new").authenticated()
                .requestMatchers(HttpMethod.GET, "/**").authenticated()
                .anyRequest().hasRole("ADMIN")
        );

        http.formLogin(form -> form
                .loginPage("/auth/login")
                .loginProcessingUrl("/auth/login")
                .defaultSuccessUrl("/problem/list", true)
                .failureUrl("/auth/login?error")
        );

        http.logout(logout -> logout
                .logoutUrl("/auth/logout")
                .logoutSuccessUrl("/auth/login?logout")
        );

        return http.build();
    }
}
