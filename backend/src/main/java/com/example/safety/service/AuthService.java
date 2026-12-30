package com.example.safety.service;

import com.example.safety.common.BusinessException;
import com.example.safety.dto.LoginRequest;
import com.example.safety.dto.LoginResponse;
import com.example.safety.dto.UserVO;
import com.example.safety.entity.AdminUser;
import com.example.safety.security.LoginUser;
import com.example.safety.security.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final AdminUserService adminUserService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public LoginResponse login(LoginRequest request) {
        if (request == null || request.getUsername() == null || request.getPassword() == null) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        AdminUser user = adminUserService.getByUsername(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        String token = tokenService.createToken(user);
        user.setLastLoginTime(LocalDateTime.now());
        adminUserService.updateById(user);
        log.info("User {} login success, tokenStore={}", user.getUsername(), tokenService.storeBackend());
        return new LoginResponse(token, "Bearer", tokenService.getTtlSeconds(),
                tokenService.storeBackend(), UserVO.from(user));
    }

    public UserVO me(LoginUser loginUser) {
        AdminUser user = adminUserService.getByUsername(loginUser.getUsername());
        if (user == null) {
            throw new BusinessException(401, "用户不存在或已失效");
        }
        return UserVO.from(user);
    }

    public void logout(String token) {
        tokenService.revoke(token);
    }
}