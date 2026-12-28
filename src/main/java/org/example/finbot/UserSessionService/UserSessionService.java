package org.example.finbot.UserSessionService;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserSessionService {

    private static final String CACHE_NAME = "user_sessions";
    private final CacheManager cacheManager;

    public  UserSessionService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public Cache getCache() {
        return cacheManager.getCache(CACHE_NAME);
    }

    public Long getTransactionId(String key){
        Cache cache = getCache();

        Cache.ValueWrapper wrapper = cache.get(key);

        if (wrapper != null) {
            log.info("Getting transactionId {} from cache for key {}", wrapper.get(), key);
            // ✅ Стало (работает и с Integer, и с Long)
            Object value = wrapper.get();
            if (value instanceof Number number) {
                return number.longValue();
            }
        }
        return null;
    }

    public void addTransaction(String key, Long transactionId){
        Cache cache = getCache();
        cache.put(key, transactionId);
    }

    public void clearTransaction(String key){
        Cache cache = getCache();
        cache.evict(key);
    }
}
