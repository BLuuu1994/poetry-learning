package com.gsw.service;

/**
 * 重复交卷异常：同一 formToken（批次号）已入库或被并发请求抢先提交时抛出，调用方应走 PRG 友好提示而非报错。
 */
public class DuplicateSubmitException extends RuntimeException {
    public DuplicateSubmitException(String message) {
        super(message);
    }
}
