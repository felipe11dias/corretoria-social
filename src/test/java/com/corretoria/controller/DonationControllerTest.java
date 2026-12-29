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
import com.corretoria.security.DonationSecurity;
import com.corretoria.security.JwtAuthenticationEntryPoint;
import com.corretoria.security.JwtAuthenticationFilter;
import com.corretoria.service.DonationService;
import com.corretoria.service.SupporterService;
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

/** Doar é de qualquer autenticado; conferir é do administrador; o ranking é público. */
@WebMvcTest(controllers = {DonationController.class, SupporterController.class})
@Import({
        GlobalExceptionHandler.class,
        JwtAuthenticationEntryPoint.class,
        com.corretoria.config.SecurityConfig.class,
        SpringDataWebAutoConfiguration.class,
        DonationControllerTest.FixedClockConfig.class
})
@TestPropertySource(properties = {
        "corretoria.problem.base-uri=https://api.corretoria.app",
        "corretoria.jwt.secret=segredo-de-teste-com-mais-de-256-bits-de-tamanho",
        "corretoria.jwt.expiration=3600000"
})
class DonationControllerTest {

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
    private DonationService donationService;

    @MockitoBean
    private SupporterService supporterService;

    // O nome importa: o @PreAuthorize resolve o bean pelo nome no SpEL.
    @MockitoBean(name = "donationSecurity")
    private DonationSecurity donationSecurity;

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
    @DisplayName("POST /donations - sem token - 401")
    void shouldRejectAnonymousDonation() throws Exception {
        mockMvc.perform(post("/api/v1/donations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 50}"))
                .andExpect(status().isUnauthorized());

        then(donationService).should(never()).create(any(), any());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("POST /donations - valor abaixo do mínimo - 400")
    void shouldRejectAmountBelowMinimum() throws Exception {
        mockMvc.perform(post("/api/v1/donations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 0.99}"))
                .andExpect(status().isBadRequest());

        then(donationService).should(never()).create(any(), any());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("POST /donations - cliente com valor válido - 201")
    void shouldLetCustomerDonate() throws Exception {
        mockMvc.perform(post("/api/v1/donations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 50, \"publiclyVisible\": true}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("GET /donations - sem ser administrador - 403")
    void shouldHideQueueFromCustomer() throws Exception {
        mockMvc.perform(get("/api/v1/donations")).andExpect(status().isForbidden());

        then(donationService).should(never()).findQueue(any(), any());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("PATCH /donations/{id}/status - doação de outra pessoa - 403")
    void shouldRejectForeignDonation() throws Exception {
        given(donationSecurity.isDonor(anyLong(), any())).willReturn(false);

        mockMvc.perform(patch("/api/v1/donations/9/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELED\"}"))
                .andExpect(status().isForbidden());

        then(donationService).should(never()).changeStatus(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PATCH /donations/{id}/status - administrador - 200")
    void shouldLetAdminDecide() throws Exception {
        mockMvc.perform(patch("/api/v1/donations/9/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CONFIRMED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /supporters e /supporters/summary - sem token - 200")
    void shouldShowRankingToVisitors() throws Exception {
        given(supporterService.findRanking(any(), any())).willReturn(Page.empty());

        mockMvc.perform(get("/api/v1/supporters?period=YEAR")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/supporters/summary")).andExpect(status().isOk());
    }
}
