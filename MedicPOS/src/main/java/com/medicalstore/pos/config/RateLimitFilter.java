package com.medicalstore.pos.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final int requestsPerMinute;
    private final int loginRequestsPerMinute;
    private final String[] trustedProxyCidrs;

    private final Map<String, RateLimitBucket> buckets = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "rate-limit-cleanup");
        t.setDaemon(true);
        return t;
    });

    @Autowired
    public RateLimitFilter(
            @Value("${farmamed.rate-limit.requests-per-minute:100}") int requestsPerMinute,
            @Value("${farmamed.rate-limit.login-requests-per-minute:5}") int loginRequestsPerMinute,
            @Value("${farmamed.rate-limit.trusted-proxies:}") String[] trustedProxyCidrs) {
        this.requestsPerMinute = requestsPerMinute;
        this.loginRequestsPerMinute = loginRequestsPerMinute;
        this.trustedProxyCidrs = trustedProxyCidrs;

        cleanupExecutor.scheduleAtFixedRate(this::cleanupOldBuckets, 5, 5, TimeUnit.MINUTES);
    }

    RateLimitFilter(int requestsPerMinute, int loginRequestsPerMinute) {
        this(requestsPerMinute, loginRequestsPerMinute, new String[0]);
    }

    RateLimitFilter(int requestsPerMinute, int loginRequestsPerMinute, String trustedProxyCidrs) {
        this(requestsPerMinute, loginRequestsPerMinute,
                trustedProxyCidrs == null || trustedProxyCidrs.isBlank()
                        ? new String[0]
                        : trustedProxyCidrs.split(","));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws IOException, ServletException {

        String clientIp = getClientIp(request);
        String path = request.getRequestURI();

        String key = clientIp + ":" + getBucketPath(path);
        int limit = getLimitForPath(path);

        RateLimitBucket bucket = buckets.computeIfAbsent(key, k -> new RateLimitBucket(limit));

        if (bucket.tryConsume()) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Please try again later.\"}");
        }
    }

    private int getLimitForPath(String path) {
        if (path.equals("/api/auth/login")) {
            return loginRequestsPerMinute;
        }
        if (path.startsWith("/api/dni/")) {
            return 30;
        }
        return requestsPerMinute;
    }

    private String getBucketPath(String path) {
        if (path.equals("/api/auth/login")) {
            return "/api/auth/login";
        }
        if (path.startsWith("/api/dni/")) {
            return "/api/dni";
        }
        return "/api";
    }

    private String getClientIp(HttpServletRequest request) {
        String remoteAddress = request.getRemoteAddr();
        if (isTrustedProxy(remoteAddress)) {
            String forwardedAddress = firstForwardedAddress(request.getHeader("X-Forwarded-For"));
            if (forwardedAddress != null) {
                return forwardedAddress;
            }
            String realAddress = normalizeAddress(request.getHeader("X-Real-IP"));
            if (realAddress != null) {
                return realAddress;
            }
        }
        return remoteAddress;
    }

    private boolean isTrustedProxy(String address) {
        for (String cidr : trustedProxyCidrs) {
            if (isAddressInCidr(address, cidr)) {
                return true;
            }
        }
        return false;
    }

    private String firstForwardedAddress(String forwardedFor) {
        if (forwardedFor == null || forwardedFor.isBlank()) {
            return null;
        }
        return normalizeAddress(forwardedFor.split(",")[0]);
    }

    private String normalizeAddress(String address) {
        if (address == null) {
            return null;
        }
        String candidate = address.trim();
        if (candidate.isEmpty() || !candidate.matches("[0-9a-fA-F:.]+")) {
            return null;
        }
        try {
            return InetAddress.getByName(candidate).getHostAddress();
        } catch (UnknownHostException e) {
            return null;
        }
    }

    private boolean isAddressInCidr(String address, String cidr) {
        if (cidr == null || cidr.isBlank()) {
            return false;
        }
        String[] parts = cidr.trim().split("/", 2);
        String networkAddress = normalizeAddress(parts[0]);
        String candidateAddress = normalizeAddress(address);
        if (networkAddress == null || candidateAddress == null) {
            return false;
        }

        try {
            byte[] network = InetAddress.getByName(networkAddress).getAddress();
            byte[] candidate = InetAddress.getByName(candidateAddress).getAddress();
            if (network.length != candidate.length) {
                return false;
            }

            int prefixLength = parts.length == 2
                    ? Integer.parseInt(parts[1])
                    : network.length * Byte.SIZE;
            if (prefixLength < 0 || prefixLength > network.length * Byte.SIZE) {
                return false;
            }

            int fullBytes = prefixLength / Byte.SIZE;
            int remainingBits = prefixLength % Byte.SIZE;
            for (int i = 0; i < fullBytes; i++) {
                if (network[i] != candidate[i]) {
                    return false;
                }
            }
            if (remainingBits == 0) {
                return true;
            }

            int mask = 0xFF & (0xFF << (Byte.SIZE - remainingBits));
            return ((network[fullBytes] & 0xFF) & mask)
                    == ((candidate[fullBytes] & 0xFF) & mask);
        } catch (UnknownHostException | NumberFormatException e) {
            return false;
        }
    }

    private void cleanupOldBuckets() {
        long now = Instant.now().toEpochMilli();
        long maxAgeMs = 10 * 60 * 1000; // 10 minutes
        buckets.entrySet().removeIf(entry -> now - entry.getValue().getLastAccess() > maxAgeMs);
    }

    @PreDestroy
    void stopCleanupExecutor() {
        cleanupExecutor.shutdownNow();
    }

    private static class RateLimitBucket {
        private final int maxTokens;
        private int tokens;
        private long lastRefill;
        private volatile long lastAccess;
        private final long refillIntervalMs = 60_000; // 1 minute

        RateLimitBucket(int maxTokens) {
            this.maxTokens = maxTokens;
            this.tokens = maxTokens;
            long now = Instant.now().toEpochMilli();
            this.lastRefill = now;
            this.lastAccess = now;
        }

        synchronized boolean tryConsume() {
            refillIfNeeded();
            lastAccess = Instant.now().toEpochMilli();
            if (tokens == 0) {
                return false;
            }
            tokens--;
            return true;
        }

        private void refillIfNeeded() {
            long now = Instant.now().toEpochMilli();
            if (now - lastRefill >= refillIntervalMs) {
                long elapsed = now - lastRefill;
                long intervals = elapsed / refillIntervalMs;
                tokens = (int) Math.min(maxTokens, (long) tokens + intervals);
                lastRefill += intervals * refillIntervalMs;
            }
        }

        long getLastAccess() {
            return lastAccess;
        }
    }
}