package com.gsw.dao;

import java.util.Date;

/**
 * 登录令牌数据访问接口。
 */
public interface UserTokenDao {
    /** 新增令牌记录（保存令牌摘要） */
    void insert(long userId, String tokenHash, Date expiresAt);

    /** 根据令牌摘要查找未过期令牌对应的用户 ID，找不到返回 null */
    Long findUserId(String tokenHash);

    /** 注销指定令牌 */
    void delete(String tokenHash);

    /** 注销指定用户的全部令牌（账号禁用时调用） */
    void deleteByUserId(long userId);

    /** 清理已过期令牌 */
    int deleteExpired();
}
