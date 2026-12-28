package com.gsw.service;

import com.gsw.bean.SensitiveWord;
import com.gsw.dao.SensitiveWordDao;
import com.gsw.dao.impl.SensitiveWordDaoImpl;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 敏感词服务：带内存快照缓存（默认 30 秒过期，后台增删后立即 reload）。
 * level=1 替换为等长「＊」；level=2 拦截并抛出 IllegalArgumentException。
 */
public class SensitiveWordService {

    private static final long CACHE_TTL_MS = 30_000L;
    private static final SensitiveWordDao DAO = new SensitiveWordDaoImpl();

    private static volatile List<SensitiveWord> cachedWords = new ArrayList<>();
    private static volatile long loadedAt = 0L;

    private synchronized void ensureLoaded() {
        if (System.currentTimeMillis() - loadedAt < CACHE_TTL_MS) return;
        try {
            List<SensitiveWord> list = DAO.findAll();
            // 长词优先匹配，避免短词先替换导致长词残留（如「垃圾广告」与「广告」）
            list.sort(Comparator.comparingInt((SensitiveWord w) -> w.getWord().length()).reversed());
            cachedWords = list;
        } catch (RuntimeException e) {
            // 词库查询失败时保留旧缓存（若有），不阻断正常访问
            System.err.println("[SensitiveWord] 加载词库失败：" + e.getMessage());
        }
        loadedAt = System.currentTimeMillis();
    }

    public void reload() {
        loadedAt = 0L;
        ensureLoaded();
    }

    /** 过滤 level=1 词为＊，并拦截包含 level=2 词的内容 */
    public String checkAndClean(String text) {
        if (text == null || text.isEmpty()) return text;
        ensureLoaded();
        for (SensitiveWord w : cachedWords) {
            if (w.getLevel() == 2 && text.contains(w.getWord())) {
                throw new IllegalArgumentException("内容包含违规词「" + w.getWord() + "」，已被拦截，请修改后重试");
            }
        }
        return cleanReplaceOnly(text);
    }

    /** 仅做 level=1 替换不抛异常，供请求参数包装器安全使用 */
    public String cleanReplaceOnly(String text) {
        if (text == null || text.isEmpty()) return text;
        ensureLoaded();
        String result = text;
        for (SensitiveWord w : cachedWords) {
            if (w.getLevel() == 1 && result.contains(w.getWord())) {
                result = result.replace(w.getWord(), repeatStar(w.getWord().length()));
            }
        }
        return result;
    }

    public boolean hasBlocked(String text) {
        if (text == null || text.isEmpty()) return false;
        ensureLoaded();
        for (SensitiveWord w : cachedWords) {
            if (w.getLevel() == 2 && text.contains(w.getWord())) return true;
        }
        return false;
    }

    private String repeatStar(int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append('＊');
        return sb.toString();
    }

    public List<SensitiveWord> listAll() {
        return DAO.findAll();
    }

    public void addWord(String word, int level) {
        String w = word == null ? "" : word.trim();
        if (w.isEmpty() || w.length() > 50) throw new IllegalArgumentException("敏感词不能为空且不超过 50 字");
        int lv = (level == 2) ? 2 : 1;
        DAO.insert(w, lv);
        reload();
    }

    public void removeWord(long id) {
        DAO.delete(id);
        reload();
    }

    public List<String> allWordsForDebug() {
        return cachedWords.stream().map(SensitiveWord::getWord).collect(Collectors.toList());
    }
}
