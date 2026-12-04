package com.medicalstore.pos.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private FilterChain filterChain;

    private RateLimitFilter filter;
    private StringWriter responseWriter;

    @BeforeEach
    void setUp() throws IOException {
        filter = new RateLimitFilter(10, 5); // 10 req/min general, 5 req/min login
        responseWriter = new StringWriter();
        lenient().when(response.getWriter()).thenReturn(new PrintWriter(responseWriter));
    }

    @AfterEach
    void tearDown() {
        filter.stopCleanupExecutor();
    }

    @Test
    void doFilterInternal_debePermitirRequestsDentroDelLimite() throws ServletException, IOException {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // When - hacer 5 requests (dentro del límite de 10)
        for (int i = 0; i < 5; i++) {
            filter.doFilterInternal(request, response, filterChain);
        }

        // Then
        verify(filterChain, times(5)).doFilter(request, response);
        assertThat(responseWriter.toString()).isEmpty();
    }

    @Test
    void doFilterInternal_debeBloquearRequestsQueExcedenLimite() throws ServletException, IOException {
        // Given
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // When - hacer 11 requests (límite es 10)
        for (int i = 0; i < 11; i++) {
            filter.doFilterInternal(request, response, filterChain);
        }

        // Then
        verify(filterChain, times(10)).doFilter(request, response);
        // El 11avo debe ser bloqueado
        assertThat(responseWriter.toString()).contains("Too Many Requests");
        assertThat(responseWriter.toString()).contains("Rate limit exceeded");
    }

    @Test
    void doFilterInternal_debeAplicarLimiteMasEstrictoParaLogin() throws ServletException, IOException {
        // Given
        when(request.getRequestURI()).thenReturn("/api/auth/login");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // When - hacer 6 requests a login (límite es 5)
        for (int i = 0; i < 6; i++) {
            filter.doFilterInternal(request, response, filterChain);
        }

        // Then
        verify(filterChain, times(5)).doFilter(request, response);
        assertThat(responseWriter.toString()).contains("Too Many Requests");
    }

    @Test
    void doFilterInternal_debeAplicarLimiteDNI() throws ServletException, IOException {
        // Given
        when(request.getRequestURI()).thenReturn("/api/dni/12345678");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // When - hacer 31 requests a DNI (límite es 30)
        for (int i = 0; i < 31; i++) {
            filter.doFilterInternal(request, response, filterChain);
        }

        // Then
        verify(filterChain, times(30)).doFilter(request, response);
        assertThat(responseWriter.toString()).contains("Too Many Requests");
    }

    @Test
    void getClientIp_ignoraXForwardedForDeUnProxyNoConfiable() throws ServletException, IOException {
        // Given
        filter.stopCleanupExecutor();
        filter = new RateLimitFilter(10, 1);
        lenient().when(request.getHeader("X-Forwarded-For")).thenReturn("192.168.1.1", "192.168.1.2");
        when(request.getRequestURI()).thenReturn("/api/auth/login");
        when(request.getRemoteAddr()).thenReturn("10.0.0.1");

        // When - changing an untrusted forwarded IP must not create another bucket
        filter.doFilterInternal(request, response, filterChain);
        filter.doFilterInternal(request, response, filterChain);

        // Then
        verify(filterChain, times(1)).doFilter(request, response);
        assertThat(responseWriter.toString()).contains("Too Many Requests");
    }

    @Test
    void getClientIp_usaXForwardedForSoloDesdeUnProxyConfiable() throws ServletException, IOException {
        // Given
        filter.stopCleanupExecutor();
        filter = new RateLimitFilter(10, 1, "10.0.0.0/8");
        when(request.getHeader("X-Forwarded-For"))
                .thenReturn("192.168.1.50", "192.168.1.51");
        when(request.getRequestURI()).thenReturn("/api/auth/login");
        when(request.getRemoteAddr()).thenReturn("10.0.0.2");

        // When
        filter.doFilterInternal(request, response, filterChain);
        filter.doFilterInternal(request, response, filterChain);

        // Then
        verify(filterChain, times(2)).doFilter(request, response);
        assertThat(responseWriter.toString()).isEmpty();
    }

    @Test
    void limiteDniSeComparteEntreRutasConDistintoDocumento() throws ServletException, IOException {
        // Given
        when(request.getRequestURI()).thenReturn("/api/dni/11111111");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        for (int i = 0; i < 30; i++) {
            filter.doFilterInternal(request, response, filterChain);
        }
        when(request.getRequestURI()).thenReturn("/api/dni/22222222");
        filter.doFilterInternal(request, response, filterChain);

        // Then
        verify(filterChain, times(30)).doFilter(request, response);
        assertThat(responseWriter.toString()).contains("Too Many Requests");
    }
}