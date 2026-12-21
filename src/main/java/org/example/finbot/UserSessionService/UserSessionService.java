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

    public UserSession getSession(Long userId){
        Cache cache = getCache();

        Cache.ValueWrapper wrapper = cache.get(userId);

        if (wrapper != null) {
            log.info("Getting UserSession from cache for userId {}", userId);
            return (UserSession) wrapper.get();
        }

        log.info("Getting new UserSession for userId{}", userId);
        UserSession userSession = new UserSession();
        cache.put(userId, userSession);
        return userSession;
    }

    public UserSession setLastTransaction(Long userId, Long transactionId, Long chatId){
        Cache cache = getCache();
        UserSession session = getSession(userId);
        session.setChatId(chatId);
        session.setLastTransactionId(transactionId);
        cache.put(userId, session);
        return session;
    }

    public Long getLastTransaction(Long userId){
        UserSession session = getSession(userId);
        return session != null ? session.getLastTransactionId() :  null;
    }

    public Long getChatId(Long userId){
        UserSession session = getSession(userId);
        return session != null ? session.getChatId() : null;
    }

    public void clearSession(Long userId){
        Cache cache = getCache();
        cache.evict(userId);
    }

}
