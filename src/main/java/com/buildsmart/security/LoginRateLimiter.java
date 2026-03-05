package com.buildsmart.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_MILLIS = 60_000L;

    private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    public synchronized void validateLoginAttempt(String key) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> deque = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());

        while (!deque.isEmpty() && now - deque.peekFirst() > WINDOW_MILLIS) {
            deque.pollFirst();
        }

        if (deque.size() >= MAX_ATTEMPTS) {
            throw new IllegalStateException("Too many login attempts. Please try again later.");
        }

        deque.addLast(now);
    }
}

