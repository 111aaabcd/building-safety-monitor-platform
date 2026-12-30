package com.example.safety;

import com.example.safety.common.BusinessException;
import com.example.safety.dto.LoginRequest;
import com.example.safety.dto.LoginResponse;
import com.example.safety.entity.AdminUser;
import com.example.safety.service.AdminUserService;
import com.example.safety.service.AuthService;
import com.example.safety.security.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AdminUserService adminUserService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenService tokenService;
    @InjectMocks
    private AuthService authService;

    private AdminUser user;
    private final String fakeToken = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @BeforeEach
    void setUp() {
        user = new AdminUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("$2a$10$hashed-password");
        user.setRealName("系统管理员");
        user.setRole("ADMIN");
        user.setPhone("13800000001");
        user.setStatus(1);
    }

    @Test
    @DisplayName("登录成功：返回令牌、用户信息，密码字段不返回真实值")
    void loginSuccess() {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("admin123");
        when(adminUserService.getByUsername("admin")).thenReturn(user);
        when(passwordEncoder.matches("admin123", user.getPassword())).thenReturn(true);
        when(tokenService.createToken(user)).thenReturn(fakeToken);
        when(tokenService.getTtlSeconds()).thenReturn(7200L);
        when(tokenService.storeBackend()).thenReturn("LOCAL_FALLBACK");
        when(adminUserService.updateById(any(AdminUser.class))).thenReturn(true);

        LoginResponse response = authService.login(req);

        assertThat(response.getToken()).isEqualTo(fakeToken);
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(7200L);
        assertThat(response.getUser().getUsername()).isEqualTo("admin");
        assertThat(response.getUser().getRole()).isEqualTo("ADMIN");
        assertThat(response.getUser().getPassword()).isNull();
        verify(adminUserService).getByUsername("admin");
        verify(adminUserService).updateById(any(AdminUser.class));
        verify(tokenService).createToken(user);
    }

    @Test
    @DisplayName("密码错误：返回 401，不生成令牌")
    void loginWrongPassword() {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("wrong");
        when(adminUserService.getByUsername("admin")).thenReturn(user);
        when(passwordEncoder.matches("wrong", user.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名或密码错误")
                .extracting("code").isEqualTo(401);
        verify(tokenService, never()).createToken(any());
    }

    @Test
    @DisplayName("用户不存在：返回 401，不生成令牌")
    void loginUserNotFound() {
        LoginRequest req = new LoginRequest();
        req.setUsername("nobody");
        req.setPassword("123456");
        when(adminUserService.getByUsername("nobody")).thenReturn(null);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名或密码错误");
        verify(passwordEncoder, never()).matches(any(), any());
        verify(tokenService, never()).createToken(any());
    }

    @Test
    @DisplayName("账号被禁用：返回 403")
    void loginDisabledUser() {
        user.setStatus(0);
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("admin123");
        when(adminUserService.getByUsername("admin")).thenReturn(user);
        when(passwordEncoder.matches("admin123", user.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("禁用")
                .extracting("code").isEqualTo(403);
        verify(tokenService, never()).createToken(any());
    }
}