package RateLimiter.factory;

import RateLimiter.enums.RateLimitType;
import RateLimiter.model.RateLimitConfig;
import RateLimiter.rateLimiter.FixedWindowRateLimiter;
import RateLimiter.rateLimiter.RateLimiter;
import RateLimiter.rateLimiter.SlidingWindowLogRateLimiter;
import RateLimiter.rateLimiter.TokenBucketRateLimiter;

public class RateLimiterFactory {
    public static RateLimiter createRateLimiter(RateLimitType algo, RateLimitConfig config){
        return  switch (algo){
            case FIXED_WINDOW -> new FixedWindowRateLimiter(config);
            case TOKEN_BUCKET -> new TokenBucketRateLimiter(config);
            case SLIDING_WINDOW_LOG -> new SlidingWindowLogRateLimiter(config);
            default ->throw new IllegalArgumentException("Unknown algorithm: " + algo);
        };
    }
}
