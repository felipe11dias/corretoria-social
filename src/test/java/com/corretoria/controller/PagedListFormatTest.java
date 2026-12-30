package com.corretoria.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.corretoria.enums.DonationStatus;
import com.corretoria.enums.ReportReason;
import com.corretoria.enums.ReportStatus;
import com.corretoria.enums.SubscriptionStatus;
import com.corretoria.exception.GlobalExceptionHandler;
import com.corretoria.security.DonationSecurity;
import com.corretoria.security.JwtAuthenticationEntryPoint;
import com.corretoria.security.JwtAuthenticationFilter;
import com.corretoria.security.RealtorPostSecurity;
import com.corretoria.security.RealtorSubscriptionSecurity;
import com.corretoria.service.DonationService;
import com.corretoria.service.ListingFavoriteService;
import com.corretoria.service.ListingReportService;
import com.corretoria.service.RealtorFollowService;
import com.corretoria.service.RealtorPostService;
import com.corretoria.service.RealtorSubscriptionService;
import com.corretoria.service.SupporterService;
import com.corretoria.vo.v1.response.DonationResponse;
import com.corretoria.vo.v1.response.ListingFavoriteResponse;
import com.corretoria.vo.v1.response.ListingReportResponse;
import com.corretoria.vo.v1.response.OwnListingReportResponse;
import com.corretoria.vo.v1.response.RealtorFollowResponse;
import com.corretoria.vo.v1.response.RealtorPostResponse;
import com.corretoria.vo.v1.response.RealtorSubscriptionResponse;
import com.corretoria.vo.v1.response.SupporterResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Toda lista paginada tem o mesmo envelope: itens em {@code _embedded}, navegação em
 * {@code _links} e contagem em {@code page}.
 */
@WebMvcTest(controllers = {
        DonationController.class,
        ListingFavoriteController.class,
        ListingReportController.class,
        RealtorFollowController.class,
        RealtorPostController.class,
        RealtorSubscriptionController.class,
        SupporterController.class
})
@Import({
        GlobalExceptionHandler.class,
        JwtAuthenticationEntryPoint.class,
        com.corretoria.config.SecurityConfig.class,
        SpringDataWebAutoConfiguration.class,
        PagedListFormatTest.FixedClockConfig.class
})
@TestPropertySource(properties = {
        "corretoria.problem.base-uri=https://api.corretoria.app",
        "corretoria.jwt.secret=segredo-de-teste-com-mais-de-256-bits-de-tamanho",
        "corretoria.jwt.expiration=3600000"
})
class PagedListFormatTest {

    private static final String API = "/api/v1";
    private static final int TOTAL_ELEMENTS = 3;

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
    private ListingFavoriteService listingFavoriteService;

    @MockitoBean
    private ListingReportService listingReportService;

    @MockitoBean
    private RealtorFollowService realtorFollowService;

    @MockitoBean
    private RealtorPostService realtorPostService;

    @MockitoBean
    private RealtorSubscriptionService realtorSubscriptionService;

    @MockitoBean
    private SupporterService supporterService;

    @MockitoBean(name = "donationSecurity")
    private DonationSecurity donationSecurity;

    @MockitoBean(name = "realtorPostSecurity")
    private RealtorPostSecurity realtorPostSecurity;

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
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("GET /favorites - envelope padrão")
    void shouldWrapFavorites() throws Exception {
        given(listingFavoriteService.findMine(any(), any()))
                .willReturn(firstPageOf(new ListingFavoriteResponse(1L, null, null)));

        expectStandardEnvelope("/favorites", "listingFavoriteResponseList");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("GET /follows - envelope padrão")
    void shouldWrapFollows() throws Exception {
        given(realtorFollowService.findMine(any(), any()))
                .willReturn(firstPageOf(new RealtorFollowResponse(1L, null, null)));

        expectStandardEnvelope("/follows", "realtorFollowResponseList");
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /realtors/{realtorId}/posts - envelope padrão")
    void shouldWrapPosts() throws Exception {
        given(realtorPostService.findByRealtor(any(), any(), any())).willReturn(firstPageOf(
                new RealtorPostResponse(1L, null, "Texto", 0, false, List.of(), null, null)));

        expectStandardEnvelope("/realtors/1/posts", "realtorPostResponseList");
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /supporters - envelope padrão")
    void shouldWrapSupporters() throws Exception {
        given(supporterService.findRanking(any(), any())).willReturn(firstPageOf(
                new SupporterResponse(1, "Marina", BigDecimal.TEN, 1, null)));

        expectStandardEnvelope("/supporters", "supporterResponseList");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("GET /reports/mine - envelope padrão")
    void shouldWrapOwnReports() throws Exception {
        given(listingReportService.findMine(any(), any())).willReturn(firstPageOf(
                new OwnListingReportResponse(1L, null, ReportReason.SUSPECTED_FRAUD, null,
                        ReportStatus.OPEN, null, null)));

        expectStandardEnvelope("/reports/mine", "ownListingReportResponseList");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /reports - envelope padrão")
    void shouldWrapReportQueue() throws Exception {
        given(listingReportService.findQueue(any(), any())).willReturn(firstPageOf(
                new ListingReportResponse(1L, null, null, ReportReason.SUSPECTED_FRAUD, null,
                        ReportStatus.OPEN, 1, null, null, null, null)));

        expectStandardEnvelope("/reports", "listingReportResponseList");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("GET /donations/mine - envelope padrão")
    void shouldWrapOwnDonations() throws Exception {
        given(donationService.findMine(any(), any())).willReturn(firstPageOf(aDonation()));

        expectStandardEnvelope("/donations/mine", "donationResponseList");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /donations - envelope padrão")
    void shouldWrapDonationQueue() throws Exception {
        given(donationService.findQueue(any(), any())).willReturn(firstPageOf(aDonation()));

        expectStandardEnvelope("/donations", "donationResponseList");
    }

    @Test
    @WithMockUser(roles = "REALTOR")
    @DisplayName("GET /subscriptions/mine - envelope padrão")
    void shouldWrapOwnSubscriptions() throws Exception {
        given(realtorSubscriptionService.findMine(any(), any()))
                .willReturn(firstPageOf(aSubscription()));

        expectStandardEnvelope("/subscriptions/mine", "realtorSubscriptionResponseList");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /subscriptions - envelope padrão")
    void shouldWrapSubscriptionQueue() throws Exception {
        given(realtorSubscriptionService.findQueue(any(), any()))
                .willReturn(firstPageOf(aSubscription()));

        expectStandardEnvelope("/subscriptions", "realtorSubscriptionResponseList");
    }

    private void expectStandardEnvelope(String path, String collectionName) throws Exception {
        mockMvc.perform(get(API + path).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded." + collectionName + ".length()").value(1))
                .andExpect(jsonPath("$._links.next.href").exists())
                .andExpect(jsonPath("$.page.totalElements").value(TOTAL_ELEMENTS))
                .andExpect(jsonPath("$.content").doesNotExist());
    }

    private static <T> Page<T> firstPageOf(T item) {
        return new PageImpl<>(List.of(item), PageRequest.of(0, 1), TOTAL_ELEMENTS);
    }

    private static DonationResponse aDonation() {
        return new DonationResponse(1L, null, BigDecimal.TEN, true, DonationStatus.PENDING,
                null, null, null);
    }

    private static RealtorSubscriptionResponse aSubscription() {
        return new RealtorSubscriptionResponse(1L, null, BigDecimal.TEN, 30,
                SubscriptionStatus.PENDING, null, null, null, null);
    }
}
