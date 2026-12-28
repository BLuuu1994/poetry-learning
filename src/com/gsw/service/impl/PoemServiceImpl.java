package com.gsw.service.impl;

import com.gsw.bean.Poem;
import com.gsw.bean.PoemLine;
import com.gsw.dao.PoemDao;
import com.gsw.dao.SearchLogDao;
import com.gsw.dao.impl.PoemDaoImpl;
import com.gsw.dao.impl.SearchLogDaoImpl;
import com.gsw.service.PoemService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PoemServiceImpl implements PoemService {

    private static final long META_TTL_MS = 10 * 60 * 1000L;

    private static volatile long metaExpireAt = 0L;
    private static List<String> cachedDynasties;
    private static List<String> cachedGenres;
    private static List<String> cachedStages;
    private static List<Map<String, String>> cachedBooks;
    private static Map<String, Map<String, Integer>> cachedDynastyCounts = new HashMap<>();
    private static Map<String, Map<String, Integer>> cachedGenreCounts = new HashMap<>();
    private static Map<String, Map<String, Integer>> cachedStageCounts = new HashMap<>();
    private static Map<String, Integer> cachedScopeCounts = new HashMap<>();

    private final PoemDao poemDao = new PoemDaoImpl();
    private final SearchLogDao searchLogDao = new SearchLogDaoImpl();

    @Override
    public List<Poem> list(String scope, String dynasty, String genre, String stage, String keyword, String book, int limit, int offset) {
        return poemDao.find(scope, dynasty, genre, stage, keyword, book, limit, offset);
    }

    @Override
    public int count(String scope, String dynasty, String genre, String stage, String keyword, String book) {
        return poemDao.count(scope, dynasty, genre, stage, keyword, book);
    }

    @Override
    public Poem detail(int id) {
        return poemDao.findById(id);
    }

    @Override
    public List<PoemLine> lines(int id) {
        return poemDao.findLines(id);
    }

    @Override
    public List<String> tags(int id) {
        return poemDao.findTags(id);
    }

    @Override
    public List<Poem> related(int id) {
        return poemDao.findRelated(id, 3);
    }

    @Override
    public List<Poem> findByCourse(int courseId) {
        return poemDao.findByCourse(courseId);
    }

    @Override
    public List<Poem> searchRelevant(String keyword, String dynasty, String genre, String stage, int limit, int offset) {
        return poemDao.searchRelevant(keyword, dynasty, genre, stage, limit, offset);
    }

    @Override
    public long countSearchRelevant(String keyword, String dynasty, String genre, String stage) {
        return poemDao.countSearchRelevant(keyword, dynasty, genre, stage);
    }

    @Override
    public List<Poem> searchSuggest(String keyword, int limit) {
        if (keyword == null || keyword.trim().length() < 2) return new ArrayList<>();
        return poemDao.searchSuggest(keyword.trim(), limit);
    }

    private static volatile List<Poem> cachedHotTop30;
    private static volatile long hotExpireAt = 0L;

    @Override
    public List<Poem> findHot(int limit) {
        if (limit <= 0) return new ArrayList<>();
        long now = System.currentTimeMillis();
        List<Poem> cached = cachedHotTop30;
        if (cached != null && now < hotExpireAt) {
            return new ArrayList<>(cached.subList(0, Math.min(limit, cached.size())));
        }
        List<Poem> top = poemDao.findHot(30);
        cachedHotTop30 = top;
        hotExpireAt = now + META_TTL_MS;
        return new ArrayList<>(top.subList(0, Math.min(limit, top.size())));
    }

    @Override
    public List<String> hotKeywords(int limit) {
        List<String> merged = new ArrayList<>(searchLogDao.hotKeywords(limit));
        String[] defaults = {"关雎", "木兰诗", "李白", "杜甫", "明月", "登鹳雀楼"};
        for (String d : defaults) {
            if (merged.size() >= limit) break;
            if (!merged.contains(d)) merged.add(d);
        }
        return merged.size() > limit ? merged.subList(0, limit) : merged;
    }

    @Override
    public void recordSearch(String keyword, Long userId, int hitCount) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            searchLogDao.insert(keyword.trim(), userId, hitCount);
        }
    }

    private String scopeKey(String scope) {
        if ("required".equals(scope)) return "required";
        if ("extend".equals(scope)) return "extend";
        return "all";
    }

    private synchronized void ensureMeta() {
        if (System.currentTimeMillis() < metaExpireAt) return;
        List<String> dynasties = poemDao.distinctDynasties();
        List<String> genres = poemDao.distinctGenres();
        List<String> stages = poemDao.distinctStages();
        List<Map<String, String>> books = poemDao.distinctBooks();
        Map<String, Map<String, Integer>> dynCounts = new HashMap<>();
        Map<String, Map<String, Integer>> genCounts = new HashMap<>();
        Map<String, Map<String, Integer>> stageCounts = new HashMap<>();
        Map<String, Integer> scopeCounts = new HashMap<>();
        String[] scopes = {"", "required", "extend"};
        for (String scope : scopes) {
            String key = scopeKey(scope);
            dynCounts.put(key, poemDao.countByDynasty(scope, null));
            genCounts.put(key, poemDao.countByGenre(scope, null));
            stageCounts.put(key, poemDao.countByStage(scope, null));
            scopeCounts.put(key, poemDao.countByScope(scope));
        }
        cachedDynasties = dynasties;
        cachedGenres = genres;
        cachedStages = stages;
        cachedBooks = books;
        cachedDynastyCounts = dynCounts;
        cachedGenreCounts = genCounts;
        cachedStageCounts = stageCounts;
        cachedScopeCounts = scopeCounts;
        metaExpireAt = System.currentTimeMillis() + META_TTL_MS;
    }

    @Override
    public List<String> dynasties() {
        ensureMeta();
        return cachedDynasties;
    }

    @Override
    public List<String> genres() {
        ensureMeta();
        return cachedGenres;
    }

    @Override
    public List<String> stages() {
        ensureMeta();
        return cachedStages;
    }

    @Override
    public List<Map<String, String>> books() {
        ensureMeta();
        return cachedBooks == null ? new ArrayList<>() : new ArrayList<>(cachedBooks);
    }

    @Override
    public Map<String, Integer> dynastyCounts(String scope, String book) {
        if (book != null && !book.trim().isEmpty()) return poemDao.countByDynasty(scope, book);
        ensureMeta();
        Map<String, Integer> map = cachedDynastyCounts.get(scopeKey(scope));
        return map == null ? new LinkedHashMap<>() : new LinkedHashMap<>(map);
    }

    @Override
    public Map<String, Integer> genreCounts(String scope, String book) {
        if (book != null && !book.trim().isEmpty()) return poemDao.countByGenre(scope, book);
        ensureMeta();
        Map<String, Integer> map = cachedGenreCounts.get(scopeKey(scope));
        return map == null ? new LinkedHashMap<>() : new LinkedHashMap<>(map);
    }

    @Override
    public Map<String, Integer> stageCounts(String scope, String book) {
        if (book != null && !book.trim().isEmpty()) return poemDao.countByStage(scope, book);
        ensureMeta();
        Map<String, Integer> map = cachedStageCounts.get(scopeKey(scope));
        return map == null ? new LinkedHashMap<>() : new LinkedHashMap<>(map);
    }

    @Override
    public int countScope(String scope) {
        ensureMeta();
        Integer n = cachedScopeCounts.get(scopeKey(scope));
        return n == null ? 0 : n;
    }

    @Override
    public void incrementView(int id) {
        poemDao.incrementView(id);
    }
}
