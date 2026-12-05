package com.morningleaf.mvc.service.impl.account;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.account.AntiSpamService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** F12: In-memory sliding-window checkout rate limiter per account and per IP (S3). */
@Service
public class AntiSpamServiceImpl implements AntiSpamService {

    private final AppSettings settings;
    private final ConcurrentHashMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public AntiSpamServiceImpl(AppSettings settings) {
        this.settings = settings;
    }

    @Override
    public void checkCheckoutRate(String accountKey, String ipKey) {
        int limit = settings.getCheckoutRateLimit();
        int windowMinutes = settings.getCheckoutRateWindowMinutes();
        if (limit <= 0 || windowMinutes <= 0) {
            return;
        }

        List<String> keys = new ArrayList<>(2);
        if (accountKey != null && !accountKey.isBlank()) {
            keys.add("acc:" + accountKey.trim());
        }
        if (ipKey != null && !ipKey.isBlank()) {
            keys.add("ip:" + ipKey.trim());
        }
        if (keys.isEmpty()) {
            return;
        }

        Instant now = Instant.now();
        Instant cutoff = now.minus(windowMinutes, ChronoUnit.MINUTES);

        // First validate all keys before recording so a blocked key does not consume quota on the other key.
        for (String key : keys) {
            Deque<Instant> bucket = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
            synchronized (bucket) {
                evictExpired(bucket, cutoff);
                if (bucket.size() >= limit) {
                    throw new BusinessException(
                            "Too many checkout attempts. Please wait " + windowMinutes + " minutes and try again.");
                }
            }
        }

        for (String key : keys) {
            Deque<Instant> bucket = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
            synchronized (bucket) {
                evictExpired(bucket, cutoff);
                bucket.addLast(now);
            }
        }
    }

    private void evictExpired(Deque<Instant> bucket, Instant cutoff) {
        while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
            bucket.removeFirst();
        }
    }
}
