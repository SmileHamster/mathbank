package com.mathbank.common.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 실제 컨트롤러와 DB 없이 SecurityConfig의 URL 권한 규칙만 검증한다. */
@SpringJUnitWebConfig(SecurityConfigTest.TestConfig.class)
class SecurityConfigTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @ParameterizedTest(name = "{0} {1}")
    @DisplayName("체험용 계정은 조회와 시험지 생성을 할 수 있다")
    @CsvSource({
            "GET,  /problem/list",
            "GET,  /problem/1",
            "GET,  /examsheet/list",
            "GET,  /examsheet/new",
            "POST, /examsheet/new",
            "GET,  /examsheet/1",
            "GET,  /examsheet/1/pdf",
            "GET,  /examsheet/1/pdf/answer",
            "GET,  /attempt/students",
            "GET,  /attempt/students/1"
    })
    void demoCanViewAndCreateExamSheet(String method, String path) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), path).with(user("demo").roles("STUDENT")))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0} {1}")
    @DisplayName("관리자 전용 기능은 체험용 계정에는 403, 관리자에게는 허용된다")
    @CsvSource({
            "GET,    /problem/new",
            "POST,   /problem/new",
            "GET,    /problem/1/edit",
            "POST,   /problem/1/edit",
            "POST,   /problem/1/delete",
            "GET,    /problem/generate",
            "POST,   /problem/generate",
            "POST,   /problem/generate/save",
            "POST,   /examsheet/1/delete",
            "GET,    /attempt/students/new",
            "POST,   /attempt/students/new",
            "GET,    /attempt/students/1/edit",
            "POST,   /attempt/students/1/edit",
            "POST,   /attempt/students/1/delete",
            "GET,    /attempt/students/1/record",
            "GET,    /attempt/students/1/record/1",
            "POST,   /attempt/students/1/record/1",
            "POST,   /llm/suggest-tags",
            "GET,    /llm/ask/1",
            "POST,   /llm/ocr",
            "POST,   /some/future/feature",
            "DELETE, /some/future/feature"
    })
    void adminOnly(String method, String path) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), path).with(user("demo").roles("STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(request(HttpMethod.valueOf(method), path).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("로그인하지 않으면 로그인 페이지로 이동한다")
    void anonymousIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/problem/list"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));
    }

    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, StubController.class})
    static class TestConfig {

        @Bean
        UserDetailsService userDetailsService() {
            return username -> {
                throw new UsernameNotFoundException(username);
            };
        }
    }

    /** 권한 검사를 통과한 모든 요청에 200을 돌려준다. */
    @RestController
    static class StubController {

        @RequestMapping("/**")
        String ok() {
            return "ok";
        }
    }
}
