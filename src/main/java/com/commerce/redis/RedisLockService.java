package com.commerce.redis;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@ConditionalOnBean(RedissonClient.class)
public class RedisLockService {

    @Autowired(required = false)
    private RedissonClient redissonClient;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    public boolean executeWithLock(String lockKey, long waitTimeSeconds, long leaseTimeSeconds, Runnable action) {
        if (redissonClient == null) {
            log.info("RedissonClient not available in current profile. Executing action synchronously for key: {}", lockKey);
            action.run();
            return true;
        }
        RLock lock = redissonClient.getLock("lock:" + lockKey);
        boolean isLocked = false;
        try {
            isLocked = lock.tryLock(waitTimeSeconds, leaseTimeSeconds, TimeUnit.SECONDS);
            if (isLocked) {
                log.info("Acquired distributed lock for key: {}", lockKey);
                action.run();
                return true;
            } else {
                log.warn("Could not acquire distributed lock for key: {} (concurrent collision)", lockKey);
                return false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Distributed lock interrupted for key: {}", lockKey, e);
            return false;
        } finally {
            if (isLocked && lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.info("Released distributed lock for key: {}", lockKey);
            }
        }
    }

    public void cacheValue(String key, Object value, long ttlMinutes) {
        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(key, value, ttlMinutes, TimeUnit.MINUTES);
        }
    }

    public Object getCachedValue(String key) {
        return redisTemplate != null ? redisTemplate.opsForValue().get(key) : null;
    }
}
