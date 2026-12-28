package com.gsw.service.impl;

import com.gsw.bean.User;
import com.gsw.dao.UserDao;
import com.gsw.dao.UserTokenDao;
import com.gsw.dao.impl.UserDaoImpl;
import com.gsw.dao.impl.UserTokenDaoImpl;
import com.gsw.service.UserService;
import com.gsw.util.PasswordUtil;
import com.gsw.util.TokenUtil;

public class UserServiceImpl implements UserService {

    private final UserDao userDao = new UserDaoImpl();
    private final UserTokenDao userTokenDao = new UserTokenDaoImpl();

    @Override
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) return null;
        User user = userDao.findByUsername(username.trim());
        if (user == null || user.getStatus() != 1) return null;
        if (!PasswordUtil.verify(password, user.getPasswordHash(), user.getSalt())) return null;
        userDao.updateLastLogin(user.getId());
        user.setLastLoginAt(new java.util.Date());
        return user;
    }

    @Override
    public void register(String username, String password, String confirmPassword, String nickname, String stage, String email) {
        String u = username == null ? "" : username.trim();
        if (!u.matches("^[A-Za-z0-9_]{4,20}$")) {
            throw new IllegalArgumentException("用户名需为 4–20 位字母、数字或下划线");
        }
        if (password == null || password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")) {
            throw new IllegalArgumentException("密码至少 8 位，且需同时包含字母与数字");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }
        if (userDao.findByUsername(u) != null) {
            throw new IllegalArgumentException("该用户名已被注册");
        }
        User user = new User();
        user.setUsername(u);
        String salt = PasswordUtil.generateSalt();
        user.setSalt(salt);
        user.setPasswordHash(PasswordUtil.hash(password, salt));
        user.setNickname(nickname == null || nickname.trim().isEmpty() ? u : nickname.trim());
        user.setRole("STUDENT");
        user.setStage(stage == null ? null : stage.trim());
        user.setEmail(email == null ? null : email.trim());
        long id = userDao.insert(user);
        if (id <= 0) {
            throw new IllegalArgumentException("注册失败，请稍后重试");
        }
    }

    @Override
    public String issueToken(User user) {
        if (user == null) throw new IllegalArgumentException("用户不存在");
        userTokenDao.deleteExpired();
        String token = TokenUtil.generate();
        userTokenDao.insert(user.getId(), TokenUtil.hash(token), TokenUtil.expireAt());
        return token;
    }

    @Override
    public User findByToken(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        Long userId = userTokenDao.findUserId(TokenUtil.hash(token.trim()));
        if (userId == null) return null;
        User user = userDao.findById(userId);
        if (user == null || user.getStatus() != 1) return null;
        return user;
    }

    @Override
    public void revokeToken(String token) {
        if (token == null || token.trim().isEmpty()) return;
        userTokenDao.delete(TokenUtil.hash(token.trim()));
    }
}
