package com.worldcupticket.ms_users.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.worldcupticket.ms_users.exception.TooManyLoginAttemptsException;

/**
 * Limita intentos fallidos de login por email y por IP.
 * Al alcanzar el maximo, bloquea completamente nuevos intentos durante 5 minutos:
 * el chequeo ocurre antes de buscar al usuario o validar la contrasena.
 */
@Service
public class LoginAttemptService {

    private static final int MAX_EMAIL_ATTEMPTS = 5;
    private static final int MAX_IP_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 5 * 60 * 1000L;

    private final Map<String, AttemptTracker> emailTrackers = new ConcurrentHashMap<>();
    private final Map<String, AttemptTracker> ipTrackers = new ConcurrentHashMap<>();

    public void checkAllowed(String email, String ip) {
        long now = System.currentTimeMillis();
        long emailRetry = retryAfterSeconds(emailTrackers.get(normalize(email)), now);
        long ipRetry = retryAfterSeconds(ipTrackers.get(normalize(ip)), now);
        long retryAfter = Math.max(emailRetry, ipRetry);
        if (retryAfter > 0) {
            throw new TooManyLoginAttemptsException(retryAfter);
        }
    }

    public void onFailure(String email, String ip) {
        long now = System.currentTimeMillis();
        recordFailure(emailTrackers, normalize(email), MAX_EMAIL_ATTEMPTS, now);
        recordFailure(ipTrackers, normalize(ip), MAX_IP_ATTEMPTS, now);
    }

    public void onSuccess(String email, String ip) {
        emailTrackers.remove(normalize(email));
        ipTrackers.remove(normalize(ip));
    }

    private void recordFailure(Map<String, AttemptTracker> trackers, String key, int maxAttempts, long now) {
        AttemptTracker tracker = trackers.computeIfAbsent(key, ignored -> new AttemptTracker());
        synchronized (tracker) {
            if (tracker.blockedUntil > now) {
                return;
            }
            tracker.failures.addLast(now);
            while (!tracker.failures.isEmpty() && tracker.failures.peekFirst() < now - LOCK_MILLIS) {
                tracker.failures.removeFirst();
            }
            if (tracker.failures.size() >= maxAttempts) {
                tracker.failures.clear();
                tracker.blockedUntil = now + LOCK_MILLIS;
            }
        }
    }

    private long retryAfterSeconds(AttemptTracker tracker, long now) {
        if (tracker == null) {
            return 0;
        }
        synchronized (tracker) {
            if (tracker.blockedUntil <= now) {
                tracker.blockedUntil = 0;
                return 0;
            }
            return Math.max(1, (tracker.blockedUntil - now + 999) / 1000);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class AttemptTracker {
        private final Deque<Long> failures = new ArrayDeque<>();
        private long blockedUntil;
    }
}
