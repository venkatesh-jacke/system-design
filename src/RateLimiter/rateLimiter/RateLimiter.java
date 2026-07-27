package RateLimiter.rateLimiter;

import RateLimiter.enums.RateLimitType;
import RateLimiter.model.RateLimitConfig;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public abstract class RateLimiter {
    protected final RateLimitConfig config;
    protected final RateLimitType type;
    public abstract boolean allowRequest(String userId);
}
