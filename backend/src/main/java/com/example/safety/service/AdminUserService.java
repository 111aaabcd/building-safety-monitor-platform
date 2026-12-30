package com.example.safety.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.safety.entity.AdminUser;
import com.example.safety.mapper.AdminUserMapper;
import org.springframework.stereotype.Service;

@Service
public class AdminUserService extends ServiceImpl<AdminUserMapper, AdminUser> {

    /**
     * 使用 MyBatis-Plus 链式查询的 .one() 获取唯一用户；
     * 数据库 username 有唯一约束，这里不再用 selectOne 手工处理多结果。
     */
    public AdminUser getByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return lambdaQuery().eq(AdminUser::getUsername, username.trim()).one();
    }
}