package com.example.safety.security;

import com.example.safety.entity.AdminUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 会话服务：优先写入 Redis，Redis 不可用时自动降级为本地内存会话，
 * 保证课堂演示环境没有安装 Redis 也能登录；Redis 恢复后新 Token 会继续写入 Redis。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {
    private static final String KEY_PREFIX = "safety:token:";
    private final SecureRandom secureRandom = new SecureRandom();
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.token.ttl-seconds:7200}")
    private long ttlSeconds;

    private final Map<String, LocalToken> localTokens = new ConcurrentHashMap<>();
    private volatile boolean redisAvailable = false;
    private volatile long lastRedisCheckMillis = 0L;

    public String createToken(AdminUser user) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        // 32 字节随机数标准 Base64 编码，长度为 44 个字符
        String token = Base64.getEncoder().encodeToString(randomBytes);
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRealName(), user.getRole());
        long expireAt = Instant.now().getEpochSecond() + ttlSeconds;
        localTokens.put(token, new LocalToken(loginUser, expireAt));
        if (canTryRedis()) {
            try {
                String json = objectMapper.writeValueAsString(new TokenPayload(loginUser, expireAt));
                redisTemplate.opsForValue().set(KEY_PREFIX + token, json, Duration.ofSeconds(ttlSeconds));
                redisAvailable = true;
            } catch (Exception ex) {
                markRedisDown(ex);
            }
        }
        return token;
    }

    public LoginUser resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        long now = Instant.now().getEpochSecond();
        LocalToken local = localTokens.get(token);
        if (local != null) {
            if (local.expireAt <= now) {
                localTokens.remove(token);
                return null;
            }
            return local.user;
        }
        if (canTryRedis()) {
            try {
                String json = redisTemplate.opsForValue().get(KEY_PREFIX + token);
                redisAvailable = true;
                if (json != null) {
                    TokenPayload payload = objectMapper.readValue(json, TokenPayload.class);
                    if (payload.expireAt > now) {
                        localTokens.put(token, new LocalToken(payload.user, payload.expireAt));
                        return payload.user;
                    }
                }
            } catch (Exception ex) {
                markRedisDown(ex);
            }
        }
        return null;
    }

    public void revoke(String token) {
        if (token == null) {
            return;
        }
        localTokens.remove(token);
        if (canTryRedis()) {
            try {
                redisTemplate.delete(KEY_PREFIX + token);
            } catch (Exception ex) {
                markRedisDown(ex);
            }
        }
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }

    public boolean isRedisAvailable() {
        return redisAvailable;
    }

    public String storeBackend() {
        return redisAvailable ? "REDIS" : "LOCAL_FALLBACK";
    }

    private boolean canTryRedis() {
        long now = System.currentTimeMillis();
        if (redisAvailable) {
            return true;
        }
        if (now - lastRedisCheckMillis > 30_000L) {
            lastRedisCheckMillis = now;
            redisAvailable = true;
            return true;
        }
        return false;
    }

    private void markRedisDown(Exception ex) {
        redisAvailable = false;
        lastRedisCheckMillis = System.currentTimeMillis();
        log.warn("Redis unavailable, token store falls back to local memory: {}", ex.getMessage());
    }

    private record LocalToken(LoginUser user, long expireAt) {
    }

    public static class TokenPayload {
        public LoginUser user;
        public long expireAt;

        public TokenPayload() {
        }

        public TokenPayload(LoginUser user, long expireAt) {
            this.user = user;
            this.expireAt = expireAt;
        }
    }
}