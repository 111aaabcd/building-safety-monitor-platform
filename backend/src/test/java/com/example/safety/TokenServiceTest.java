package com.example.safety;

import com.example.safety.entity.AdminUser;
import com.example.safety.security.LoginUser;
import com.example.safety.security.TokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {
    @Mock
    private StringRedisTemplate redisTemplate;
    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new TokenService(redisTemplate, new ObjectMapper());
        ReflectionTestUtils.setField(tokenService, "ttlSeconds", 7200L);
    }

    @Test
    @DisplayName("安全随机令牌：SecureRandom 32 字节，Base64 编码长度为 44")
    void tokenIs32BytesBase64() {
        AdminUser user = new AdminUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRealName("系统管理员");
        user.setRole("ADMIN");

        String token = tokenService.createToken(user);

        assertThat(token).hasSize(44);
        byte[] decoded = Base64.getDecoder().decode(token);
        assertThat(decoded).hasSize(32);
        LoginUser loginUser = tokenService.resolve(token);
        assertThat(loginUser).isNotNull();
        assertThat(loginUser.getUsername()).isEqualTo("admin");
        assertThat(loginUser.getRole()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("连续生成的两个令牌不相同")
    void tokenIsRandom() {
        AdminUser user = new AdminUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRole("ADMIN");

        String t1 = tokenService.createToken(user);
        String t2 = tokenService.createToken(user);

        assertThat(t1).isNotEqualTo(t2);
        assertThat(t1).hasSize(44);
        assertThat(t2).hasSize(44);
    }

    @Test
    @DisplayName("退出登录后令牌失效")
    void revokedTokenCannotResolve() {
        AdminUser user = new AdminUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRole("ADMIN");
        String token = tokenService.createToken(user);

        tokenService.revoke(token);

        assertThat(tokenService.resolve(token)).isNull();
        assertThat(tokenService.resolve("not-exists")).isNull();
    }
}