package com.corretoria.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.corretoria.exception.GlobalExceptionHandler;
import com.corretoria.security.JwtAuthenticationEntryPoint;
import com.corretoria.security.JwtAuthenticationFilter;
import com.corretoria.security.RealtorSubscriptionSecurity;
import com.corretoria.service.RealtorSubscriptionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.data.web.SpringDataWebAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** O plano é público; assinar é do corretor; conferir é do administrador. */
@WebMvcTest(controllers = RealtorSubscriptionController.class)
@Import({
        GlobalExceptionHandler.class,
        JwtAuthenticationEntryPoint.class,
        com.corretoria.config.SecurityConfig.class,
        SpringDataWebAutoConfiguration.class,
        RealtorSubscriptionControllerTest.FixedClockConfig.class
})
@TestPropertySource(properties = {
        "corretoria.problem.base-uri=https://api.corretoria.app",
        "corretoria.jwt.secret=segredo-de-teste-com-mais-de-256-bits-de-tamanho",
        "corretoria.jwt.expiration=3600000"
})
class RealtorSubscriptionControllerTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RealtorSubscriptionService realtorSubscriptionService;

    // O nome importa: o @PreAuthorize resolve o bean pelo nome no SpEL.
    @MockitoBean(name = "realtorSubscriptionSecurity")
    private RealtorSubscriptionSecurity realtorSubscriptionSecurity;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @BeforeEach
    void passThroughJwtFilter() throws Exception {
        willAnswer(call -> {
            FilterChain chain = call.getArgument(2);
            chain.doFilter(call.getArgument(0, ServletRequest.class),
                    call.getArgument(1, ServletResponse.class));
            return null;
        }).given(jwtAuthenticationFilter).doFilter(any(), any(), any());
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /subscriptions/plan - sem token - 200")
    void shouldShowPlanToVisitors() throws Exception {
        mockMvc.perform(get("/api/v1/subscriptions/plan")).andExpect(status().isOk());
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /subscriptions/mine - sem token - 401")
    void shouldRejectAnonymousHistory() throws Exception {
        mockMvc.perform(get("/api/v1/subscriptions/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("POST /subscriptions - cliente - 403")
    void shouldRejectCustomer() throws Exception {
        mockMvc.perform(post("/api/v1/subscriptions")).andExpect(status().isForbidden());

        then(realtorSubscriptionService).should(never()).subscribe(any());
    }

    @Test
    @WithMockUser(roles = "REALTOR")
    @DisplayName("POST /subscriptions - corretor - 201")
    void shouldLetRealtorSubscribe() throws Exception {
        mockMvc.perform(post("/api/v1/subscriptions")).andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "REALTOR")
    @DisplayName("GET /subscriptions - corretor - 403: a fila é do administrador")
    void shouldHideQueueFromRealtor() throws Exception {
        given(realtorSubscriptionService.findQueue(any(), any())).willReturn(Page.empty());

        mockMvc.perform(get("/api/v1/subscriptions")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "REALTOR")
    @DisplayName("PATCH /subscriptions/{id}/status - assinatura de outro corretor - 403")
    void shouldRejectForeignSubscription() throws Exception {
        given(realtorSubscriptionSecurity.isOwner(anyLong(), any())).willReturn(false);

        mockMvc.perform(patch("/api/v1/subscriptions/3/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELED\"}"))
                .andExpect(status().isForbidden());

        then(realtorSubscriptionService).should(never()).changeStatus(anyLong(), any(), any());
    }
}
