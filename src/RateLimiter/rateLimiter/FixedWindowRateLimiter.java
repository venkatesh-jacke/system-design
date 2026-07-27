package RateLimiter.rateLimiter;

import RateLimiter.enums.RateLimitType;
import RateLimiter.model.RateLimitConfig;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class FixedWindowRateLimiter extends RateLimiter {

    /*
     * Stores the number of requests made by each user
     * in the CURRENT fixed window.
     *
     * Example:
     * user1 -> 7
     * user2 -> 3
     */
    private final Map<String, Integer> requestCount =
            new ConcurrentHashMap<>();

    /*
     * Stores the current window number for each user.
     *
     * Example:
     *
     * Window Size = 60 sec
     *
     * Current Window = 458923
     *
     * user1 -> 458923
     */
    private final Map<String, Long> windowStart =
            new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(RateLimitConfig config) {
        super(config, RateLimitType.FIXED_WINDOW);
    }

    @Override
    public boolean allowRequest(String userId) {

        /*
         * Lambdas cannot modify local variables.
         * AtomicBoolean is used to communicate whether
         * this request is allowed.
         */
        AtomicBoolean allowed = new AtomicBoolean(false);

        /*
         * Calculate the current window number.
         *
         * Example:
         *
         * Window Size = 60 sec
         *
         * Current Time = 125 sec
         *
         * Window Number = 125 / 60 = 2
         *
         * Windows become:
         *
         * Window 0 : 0-59
         * Window 1 : 60-119
         * Window 2 : 120-179
         */
        long currentReqWindow = System.currentTimeMillis() / 1000 / config.getWindowInSeconds();

        /*
         * Atomically update this user's request count.
         */
        requestCount.compute(userId, (id, count) -> {

            /*
             * Get the window in which the user's last request was made.
             *
             * First request defaults to the current window.
             */
            long lastReqWindow = windowStart.getOrDefault(id, currentReqWindow);

            /*
             * If we've entered a new window,
             * reset the counter.
             */
            if (lastReqWindow != currentReqWindow) {

                // Save new window number.
                windowStart.put(id, currentReqWindow);

                // First request of new window.
                allowed.set(true);

                return 1;
            }

            /*
             * First request ever from this user.
             */
            if (count == null) {

                windowStart.put(id, currentReqWindow);

                allowed.set(true);

                return 1;
            }

            /*
             * Request count is still below limit.
             */
            if (count < config.getMaxRequests()) {

                allowed.set(true);

                return count + 1;
            }

            /*
             * User has already consumed all requests
             * for this fixed window.
             */
            return count;
        });

        return allowed.get();
    }
}