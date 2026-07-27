package RateLimiter.rateLimiter;

import RateLimiter.enums.RateLimitType;
import RateLimiter.model.RateLimitConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class TokenBucketRateLimiter extends RateLimiter {

    /*
     * Stores the current number of available tokens for each user.
     *
     * Example:
     * user1 -> 8
     * user2 -> 3
     *
     * ConcurrentHashMap is used because multiple threads may access
     * or update the same user's bucket simultaneously.
     */
    private final Map<String, Integer> tokens = new ConcurrentHashMap<>();

    /*
     * Stores the last time tokens were refilled for each user.
     *
     * Example:
     * user1 -> 1721212345678
     *
     * Used to calculate how many new tokens should be added.
     */
    private final Map<String, Long> lastRefillTime = new HashMap<>();

    public TokenBucketRateLimiter(RateLimitConfig config) {
        super(config, RateLimitType.TOKEN_BUCKET);
    }

    @Override
    public boolean allowRequest(String userId) {

        /*
         * compute() returns the updated token count, not whether
         * the request is allowed.
         *
         * We use AtomicBoolean so the lambda can communicate
         * the result back to this method.
         */
        AtomicBoolean allowed = new AtomicBoolean(false);

        long now = System.currentTimeMillis();

        /*
         * compute() performs the read-modify-write operation atomically
         * for a particular key.
         *
         * This prevents race conditions when multiple requests from
         * the same user arrive simultaneously.
         */
        tokens.compute(userId, (id, availableTokens) -> {

            /*
             * Recalculate the number of tokens based on the elapsed time.
             */
            int currentTokens = refillTokens(userId, now);

            if (currentTokens > 0) {

                // There is at least one token available.
                // Allow this request.
                allowed.set(true);

                // Consume one token.
                return currentTokens - 1;
            }

            // No tokens available.
            // Reject request and keep token count as 0.
            return currentTokens;
        });

        return allowed.get();
    }

    /**
     * Refills tokens based on elapsed time.
     *
     * Example:
     *
     * Max Requests = 10
     * Window = 60 seconds
     *
     * Refill Rate = 60 / 10 = 6 seconds/token
     *
     * So:
     *
     * After 6 seconds  -> +1 token
     * After 12 seconds -> +2 tokens
     * After 30 seconds -> +5 tokens
     * After 60 seconds -> bucket becomes full (10 tokens)
     */
    private int refillTokens(String userId, long now) {

        /*
         * Time required to generate ONE token.
         *
         * Example:
         *
         * Window = 60 sec
         * Capacity = 10
         *
         * refillRate = 6 sec/token
         */
        double refillRate = (double) config.getWindowInSeconds() / config.getMaxRequests();

        /*
         * First request from this user.
         * Initialize refill time.
         */
        lastRefillTime.putIfAbsent(userId, now);

        long lastRefill = lastRefillTime.get(userId);

        /*
         * Calculate elapsed time.
         */
        long elapsedSeconds = (now - lastRefill) / 1000;

        /*
         * Number of tokens earned since last refill.
         *
         * Example:
         *
         * elapsed = 18 sec
         * refillRate = 6 sec/token
         *
         * refillTokens = 3
         */
        int refillTokens = (int) (elapsedSeconds / refillRate);

        /*
         * Current bucket state.
         *
         * First request:
         * bucket starts full.
         */
        int currentTokens = tokens.getOrDefault(userId, config.getMaxRequests());

        /*
         * Add newly generated tokens.
         *
         * Never exceed bucket capacity.
         */
        currentTokens = Math.min(
                config.getMaxRequests(),
                currentTokens + refillTokens
        );

        /*
         * Update refill timestamp only if
         * at least one token was generated.
         */
        if (refillTokens > 0) {
            lastRefillTime.put(userId, now);
        }

        return currentTokens;
    }
}