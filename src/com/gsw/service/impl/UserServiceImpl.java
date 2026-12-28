package com.gsw.service.impl;

import com.gsw.bean.User;
import com.gsw.dao.UserDao;
import com.gsw.dao.UserTokenDao;
import com.gsw.dao.impl.UserDaoImpl;
import com.gsw.dao.impl.UserTokenDaoImpl;
import com.gsw.service.SensitiveWordService;
import com.gsw.service.UserService;
import com.gsw.util.PasswordUtil;
import com.gsw.util.TokenUtil;
import com.gsw.util.Validator;

public class UserServiceImpl implements UserService {

    private final UserDao userDao = new UserDaoImpl();
    private final UserTokenDao userTokenDao = new UserTokenDaoImpl();
    private final SensitiveWordService wordService = new SensitiveWordService();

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
    public long register(String username, String password, String confirmPassword, String nickname,
                         String stage, String email, String textbookEdition, String studyGoal, boolean agreed) {
        // 服务端强制红线：先校验文本全部通过再建号，避免留下半截账号
        Validator.requireAgree(agreed);
        String u = Validator.requireUsername(username);
        Validator.requirePassword(password, confirmPassword);
        String cleanNick = wordService.checkAndClean(Validator.cleanNicknameLength(nickname, u));
        String s = Validator.normalizeStage(stage);
        String ed = Validator.normalizeEdition(textbookEdition);
        String em = Validator.normalizeEmail(email);
        String goal = wordService.checkAndClean(Validator.normalizeStudyGoalLength(studyGoal));

        if (userDao.findByUsername(u) != null) {
            throw new IllegalArgumentException("该用户名已被注册");
        }
        User user = new User();
        user.setUsername(u);
        String salt = PasswordUtil.generateSalt();
        user.setSalt(salt);
        user.setPasswordHash(PasswordUtil.hash(password, salt));
        user.setNickname(cleanNick);
        // 安全红线：公开注册身份只能是学生，忽略任何伪造 role 参数
        user.setRole("STUDENT");
        user.setStage(s);
        user.setTextbookEdition(ed);
        user.setStudyGoal(goal);
        user.setEmail(em);
        long id;
        try {
            id = userDao.insert(user);
        } catch (RuntimeException e) {
            if (isDuplicateKey(e)) {
                throw new IllegalArgumentException("该用户名已被注册");
            }
            throw e;
        }
        if (id <= 0) {
            throw new IllegalArgumentException("注册失败，请稍后重试");
        }
        return id;
    }

    private boolean isDuplicateKey(Throwable t) {
        Throwable cur = t;
        while (cur != null) {
            if (cur instanceof java.sql.SQLIntegrityConstraintViolationException) return true;
            cur = cur.getCause();
        }
        return false;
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
