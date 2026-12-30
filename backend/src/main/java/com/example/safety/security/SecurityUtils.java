package com.example.safety.security;

import com.example.safety.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser user)) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return user;
    }

    public static String currentUsername() {
        return currentUser().getUsername();
    }

    public static String currentToken(HttpServletRequestHolder holder) {
        return holder == null ? null : holder.token();
    }

    public record HttpServletRequestHolder(String token) {
    }
}