package RateLimiter.rateLimiter;

import RateLimiter.enums.RateLimitType;
import RateLimiter.model.RateLimitConfig;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class SlidingWindowLogRateLimiter extends RateLimiter {

    /*
     * Stores request timestamps for every user.
     *
     * Example:
     *
     * User1 -> [10, 15, 22]
     * User2 -> [18, 25]
     *
     * Each queue contains timestamps of requests
     * that are still inside the current sliding window.
     */
    private final Map<String, Queue<Long>> requestLog = new ConcurrentHashMap<>();

    public SlidingWindowLogRateLimiter(RateLimitConfig config) {
        super(config, RateLimitType.SLIDING_WINDOW_LOG);
    }

    @Override
    public boolean allowRequest(String userId) {

        /*
         * Lambdas cannot modify local variables.
         * AtomicBoolean is used to return whether
         * the request is allowed.
         */
        AtomicBoolean allowed = new AtomicBoolean(false);

        /*
         * Current timestamp in seconds.
         */
        long now = System.currentTimeMillis() / 1000;

        /*
         * compute() performs an atomic read-modify-write
         * for this particular user.
         */
        requestLog.compute(userId, (id, log) -> {

            /*
             * First request from this user.
             * Create an empty request history.
             */
            if (log == null) {
                log = new ArrayDeque<>();
            }

            /*
             * Remove all requests that have moved outside
             * the sliding window.
             *
             * Example:
             *
             * Window = 60 sec
             *
             * Current time = 100
             *
             * Request timestamps:
             * [30, 45, 70, 80]
             *
             * Remove:
             * 30 (100-30 = 70 sec)
             *
             * Keep:
             * 45 (55 sec ago)
             * 70 (30 sec ago)
             * 80 (20 sec ago)
             */
            while (!log.isEmpty()
                    && (now - log.peek()) >= config.getWindowInSeconds()) {
                log.poll();
            }

            /*
             * If current number of requests inside the
             * sliding window is less than the limit,
             * allow this request.
             */
            if (log.size() < config.getMaxRequests()) {

                // Store current request timestamp.
                log.add(now);

                // Mark request as allowed.
                allowed.set(true);
            }

            return log;
        });

        return allowed.get();
    }
}