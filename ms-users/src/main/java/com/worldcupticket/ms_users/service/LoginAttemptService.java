package com.worldcupticket.ms_users.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.worldcupticket.ms_users.exception.TooManyLoginAttemptsException;

@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_MILLIS = 5 * 60 * 1000L;

    private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    public void checkAllowed(String key) {
        Deque<Long> queue = attempts.get(key);
        if (queue == null) {
            return;
        }
        synchronized (queue) {
            clean(queue, System.currentTimeMillis());
            if (queue.size() >= MAX_ATTEMPTS) {
                throw new TooManyLoginAttemptsException();
            }
        }
    }

    public void onFailure(String key) {
        Deque<Long> queue = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (queue) {
            long now = System.currentTimeMillis();
            clean(queue, now);
            queue.addLast(now);
        }
    }

    public void onSuccess(String key) {
        attempts.remove(key);
    }

    private void clean(Deque<Long> queue, long now) {
        while (!queue.isEmpty() && queue.peekFirst() < now - WINDOW_MILLIS) {
            queue.removeFirst();
        }
    }
}
