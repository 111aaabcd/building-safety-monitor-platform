package com.example.safety.dto;

import com.example.safety.entity.AdminUser;
import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String realName;
    private String role;
    private String phone;
    private Integer status;
    /**
     * 仅用于兼容“密码字段不返回真实值”的接口约定，永远不赋值，序列化为 null。
     */
    private String password;

    public static UserVO from(AdminUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setPhone(user.getPhone());
        vo.setStatus(user.getStatus());
        vo.setPassword(null);
        return vo;
    }
}