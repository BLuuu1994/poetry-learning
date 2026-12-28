package com.gsw.service;

import com.gsw.bean.User;

public interface UserService {
    User login(String username, String password);
    /** 完整注册（服务端强校验 + 敏感词清洗），返回新用户 ID；身份固定为 STUDENT */
    long register(String username, String password, String confirmPassword, String nickname,
                  String stage, String email, String textbookEdition, String studyGoal, boolean agreed);
    default long register(String username, String password, String confirmPassword, String nickname, String stage, String email) {
        return register(username, password, confirmPassword, nickname, stage, email, "部编版", null, true);
    }
    /** 为登录成功的用户签发令牌，返回客户端应保存的原始令牌 */
    String issueToken(User user);
    /** 根据令牌查找有效用户，令牌无效或用户被禁用时返回 null */
    User findByToken(String token);
    /** 注销令牌 */
    void revokeToken(String token);
}
