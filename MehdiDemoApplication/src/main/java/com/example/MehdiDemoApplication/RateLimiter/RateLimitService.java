package com.example.MehdiDemoApplication.RateLimiter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class RateLimitService {
    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);

    private static final String ROLE_GUEST = "ROLE_GUEST";
    private static final String ROLE_USER = "ROLE_USER";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public ConsumptionProbe consume(Authentication authentication, String endpointKey) {
        String role = resolveRole(authentication);
        String principal = authentication.getName();
        String bucketKey = role + ":" + principal + ":" + endpointKey;

        Bucket bucket = buckets.computeIfAbsent(bucketKey, key -> {
            log.info("Creating rate limit bucket for principal={} role={} endpoint={}", principal, role, endpointKey);
            return createBucket(role);
        });
        return bucket.tryConsumeAndReturnRemaining(1);
    }

    private String resolveRole(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse(ROLE_GUEST);
    }

    private Bucket createBucket(String role) {
        if (ROLE_ADMIN.equals(role)) {
            return Bucket.builder()
                    .addLimit(Bandwidth.classic(1000, Refill.greedy(1000, Duration.ofMinutes(10))))
                    .build();
        }

        if (ROLE_USER.equals(role)) {
            return Bucket.builder()
                    .addLimit(Bandwidth.classic(10, Refill.greedy(10, Duration.ofMinutes(10))))
                    .build();
        }

        return Bucket.builder()
                .addLimit(Bandwidth.classic(3, Refill.greedy(3, Duration.ofMinutes(10))))
                .build();
    }
}
