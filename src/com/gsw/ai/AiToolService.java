package com.gsw.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.gsw.bean.Poem;
import com.gsw.bean.PoemLine;
import com.gsw.bean.StudyPlan;
import com.gsw.bean.User;
import com.gsw.service.PoemService;
import com.gsw.service.StudyService;
import com.gsw.service.impl.PoemServiceImpl;
import com.gsw.service.impl.StudyServiceImpl;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AI 智能助教的工具集：站内诗文检索、诗文详情/创作背景、联网搜索、站内导航、个人学习数据与背诵计划。
 * 所有写操作都做登录校验与业务校验，导航路径走白名单。
 */
public class AiToolService {

    private final User user;
    private final String ctx;
    private final PoemService poemService = new PoemServiceImpl();
    private final StudyService studyService = new StudyServiceImpl();

    public AiToolService(User user, String ctx) {
        this.user = user;
        this.ctx = ctx == null ? "" : ctx;
    }

    public static class Action {
        public String label;
        public String url;
    }

    public static class ToolResult {
        public String json;
        public String status;
        public final List<Action> actions = new ArrayList<>();
    }

    private static final Set<String> ALLOWED_PATHS = new HashSet<>(Arrays.asList(
            "/home", "/library", "/required", "/extend", "/course", "/exam", "/detail",
            "/mine", "/teacher", "/admin", "/rules", "/search", "/login", "/register"));

    private static final Set<String> ALLOWED_QUERY_KEYS = new HashSet<>(Arrays.asList(
            "id", "poemId", "mode", "q", "keyword", "tab", "page", "dynasty", "genre", "stage", "book"));

    public JsonArray definitions() {
        JsonArray tools = new JsonArray();

        tools.add(functionDef("search_poems",
                "在站内诗词数据库中检索诗文（按篇名、作者、名句、正文检索）。返回诗文ID、标题、作者、朝代、名句、分类与站内详情链接。当用户提到某首诗、某位诗人、某句名句，需要先定位篇目时调用。",
                props(
                        "query", prop("query", "string", "检索关键词，如篇名、作者、名句片段", true),
                        "scope", prop("scope", "string", "检索范围：all（全部，默认）、required（课内必学）、extend（课外拓展）", false),
                        "limit", prop("limit", "integer", "返回条数，默认 5，最多 8", false)
                ),
                new String[]{"query"}));

        tools.add(functionDef("get_poem_detail",
                "获取站内某篇诗文的完整信息：原文、逐句注释与译文、赏析、创作背景、作者介绍、教材册次与站内链接。回答诗词讲解、创作背景、字词注释类问题前优先调用。可用诗文ID，或标题+作者查询。",
                props(
                        "id", prop("id", "integer", "诗文ID（已知时优先传）", false),
                        "title", prop("title", "string", "诗文标题，如 静夜思、关雎", false),
                        "author", prop("author", "string", "作者姓名，用于消歧，如 李白", false)
                ),
                new String[]{}));

        tools.add(functionDef("web_search",
                "联网搜索互联网上的公开资料（用于补充诗词创作背景、作者生平、文学常识、最新信息等）。返回搜索结果标题、摘要与链接，请在回答中注明参考来源。",
                props("query", prop("query", "string", "搜索关键词，尽量简洁准确", true)),
                new String[]{"query"}));

        tools.add(functionDef("navigate",
                "生成一个可点击的站内跳转按钮，用于引导用户访问指定页面。当用户想打开某个页面，或你推荐用户去某页面继续学习时调用。",
                props(
                        "path", prop("path", "string", "站内相对路径，如 /library、/required、/extend、/course、/exam、/exam?mode=wrong、/detail?id=123、/mine、/rules、/search?q=明月", true),
                        "label", prop("label", "string", "按钮文字，简短，如 前往诗文库、打开《静夜思》", true)
                ),
                new String[]{"path", "label"}));

        tools.add(functionDef("get_my_learning",
                "获取当前登录用户的学习概况：进行中的背诵计划、已学篇数、错题数、已攻克错题、收藏数、连续学习天数等。制定个性化学习计划前可先调用。",
                props(), new String[]{}));

        tools.add(functionDef("add_study_plan",
                "把一篇诗文加入当前登录用户的背诵计划并设置截止日期。仅当用户明确要求“加入背诵计划/制定背诵计划”时调用；未登录时会返回需要登录的提示。",
                props(
                        "poem_id", prop("poem_id", "integer", "诗文ID（已知时优先传）", false),
                        "poem_title", prop("poem_title", "string", "诗文标题，如 静夜思", false),
                        "author", prop("author", "string", "作者姓名，可选", false),
                        "target_date", prop("target_date", "string", "截止日期，格式 YYYY-MM-DD；不传默认 3 天后", false)
                ),
                new String[]{}));

        return tools;
    }

    private JsonObject functionDef(String name, String description, JsonObject properties, String[] required) {
        JsonObject fn = new JsonObject();
        fn.addProperty("name", name);
        fn.addProperty("description", description);
        JsonObject params = new JsonObject();
        params.addProperty("type", "object");
        params.add("properties", properties);
        JsonArray req = new JsonArray();
        for (String r : required) req.add(r);
        params.add("required", req);
        fn.add("parameters", params);
        JsonObject tool = new JsonObject();
        tool.addProperty("type", "function");
        tool.add("function", fn);
        return tool;
    }

    private JsonObject props(Object... nameAndSchema) {
        JsonObject obj = new JsonObject();
        for (int i = 0; i + 1 < nameAndSchema.length; i += 2) {
            obj.add((String) nameAndSchema[i], (JsonObject) nameAndSchema[i + 1]);
        }
        return obj;
    }

    private JsonObject prop(String name, String type, String desc, boolean required) {
        JsonObject p = new JsonObject();
        p.addProperty("type", type);
        p.addProperty("description", desc);
        return p;
    }

    public ToolResult execute(String name, JsonObject args) {
        ToolResult res = new ToolResult();
        if (args == null) args = new JsonObject();
        try {
            if ("search_poems".equals(name)) {
                return searchPoems(args);
            } else if ("get_poem_detail".equals(name)) {
                return getPoemDetail(args);
            } else if ("web_search".equals(name)) {
                return webSearch(args);
            } else if ("navigate".equals(name)) {
                return navigate(args);
            } else if ("get_my_learning".equals(name)) {
                return getMyLearning();
            } else if ("add_study_plan".equals(name)) {
                return addStudyPlan(args);
            }
        } catch (Exception e) {
            res.json = errorJson("工具执行失败：" + safeMessage(e));
            return res;
        }
        res.json = errorJson("未知工具：" + name);
        return res;
    }

    private ToolResult searchPoems(JsonObject args) {
        ToolResult res = new ToolResult();
        String query = str(args, "query");
        if (query.isEmpty()) { res.json = errorJson("query 不能为空"); return res; }
        if (query.length() > 50) query = query.substring(0, 50);
        int limit = intVal(args, "limit", 5);
        limit = Math.max(1, Math.min(limit, 8));
        res.status = "正在站内检索诗文：" + cut(query, 20);

        List<Poem> list = poemService.searchRelevant(query, null, null, null, limit, 0);
        if (list.isEmpty() && query.length() <= 4) {
            list = poemService.list("all", null, null, null, query, null, limit, 0);
        }
        JsonObject out = new JsonObject();
        out.addProperty("ok", true);
        out.addProperty("query", query);
        out.addProperty("count", list.size());
        JsonArray items = new JsonArray();
        for (int i = 0; i < list.size(); i++) {
            Poem p = list.get(i);
            JsonObject item = new JsonObject();
            item.addProperty("id", p.getId());
            item.addProperty("title", p.getTitle());
            item.addProperty("author", p.getAuthorName());
            item.addProperty("dynasty", p.getDynastyName());
            item.addProperty("genre", p.getGenreName() == null ? "" : p.getGenreName());
            item.addProperty("scope", p.getScopeLabel());
            item.addProperty("famousLine", p.getFamousLine() == null ? "" : p.getFamousLine());
            item.addProperty("url", ctx + "/detail?id=" + p.getId());
            items.add(item);
            if (i < 3) addAction(res, "打开《" + cut(p.getTitle(), 16) + "》", ctx + "/detail?id=" + p.getId());
        }
        out.add("items", items);
        if (list.isEmpty()) out.addProperty("hint", "站内未检索到匹配诗文，可尝试更短关键词或改用 web_search 联网查询");
        res.json = out.toString();
        return res;
    }

    private ToolResult getPoemDetail(JsonObject args) {
        ToolResult res = new ToolResult();
        int id = intVal(args, "id", 0);
        String title = str(args, "title");
        String author = str(args, "author");
        res.status = title.isEmpty() ? "正在查阅诗文资料" : ("正在查阅《" + cut(title, 20) + "》的站内资料");
        Poem poem = null;
        if (id > 0) {
            poem = poemService.detail(id);
        }
        if (poem == null && !title.isEmpty()) {
            poem = findPoemByTitle(title, author);
        }
        if (poem == null) {
            res.json = errorJson("站内未找到该诗文，请先调用 search_poems 确认篇名，或使用 web_search 联网查询");
            return res;
        }
        JsonObject out = new JsonObject();
        out.addProperty("ok", true);
        out.addProperty("id", poem.getId());
        out.addProperty("title", poem.getTitle());
        out.addProperty("author", poem.getAuthorName());
        out.addProperty("dynasty", poem.getDynastyName());
        out.addProperty("genre", poem.getGenreName() == null ? "" : poem.getGenreName());
        out.addProperty("scope", poem.getScopeLabel());
        out.addProperty("gradeStage", poem.getGradeStage() == null ? "" : poem.getGradeStage());
        out.addProperty("textbook", poem.getTextbookEdition() == null ? ""
                : (poem.getTextbookEdition() + " " + (poem.getTextbookVolume() == null ? "" : poem.getTextbookVolume())).trim());
        out.addProperty("content", cut(poem.getContent(), 1800));
        out.addProperty("translation", cut(poem.getTranslation(), 1500));
        out.addProperty("appreciation", cut(poem.getAppreciation(), 1500));
        out.addProperty("background", cut(poem.getBackground(), 1200));
        out.addProperty("authorIntro", cut(poem.getAuthorIntro(), 800));
        out.addProperty("famousLine", poem.getFamousLine() == null ? "" : poem.getFamousLine());
        out.addProperty("url", ctx + "/detail?id=" + poem.getId());

        List<PoemLine> lines = poemService.lines(poem.getId());
        if (lines != null && !lines.isEmpty()) {
            JsonArray arr = new JsonArray();
            int count = 0;
            for (PoemLine l : lines) {
                if (count++ >= 40) break;
                JsonObject o = new JsonObject();
                o.addProperty("line", l.getLineText());
                if (l.getNote() != null && !l.getNote().isEmpty()) o.addProperty("note", cut(l.getNote(), 180));
                if (l.getTrans() != null && !l.getTrans().isEmpty()) o.addProperty("trans", cut(l.getTrans(), 180));
                arr.add(o);
            }
            out.add("lines", arr);
        }
        if (isBlank(poem.getBackground())) {
            out.addProperty("backgroundHint", "站内暂无本篇创作背景资料，建议调用 web_search 联网查询后综合回答");
        }
        addAction(res, "打开《" + cut(poem.getTitle(), 16) + "》", ctx + "/detail?id=" + poem.getId());
        res.json = out.toString();
        return res;
    }

    private Poem findPoemByTitle(String title, String author) {
        String t = title.trim();
        List<Poem> candidates = new ArrayList<>();
        if (t.length() >= 2) {
            candidates.addAll(poemService.searchRelevant(t, null, null, null, 8, 0));
        }
        if (candidates.isEmpty()) {
            candidates.addAll(poemService.list("all", null, null, null, t, null, 8, 0));
        }
        Poem fallback = null;
        for (Poem p : candidates) {
            boolean titleEq = t.equals(p.getTitle());
            boolean titleContains = p.getTitle() != null && (p.getTitle().contains(t) || t.contains(p.getTitle()));
            boolean authorMatch = author.isEmpty() || (p.getAuthorName() != null && p.getAuthorName().contains(author));
            if (titleEq && authorMatch) return p;
            if (titleContains && authorMatch && fallback == null) fallback = p;
            if (fallback == null && titleContains) fallback = p;
        }
        return fallback;
    }

    private ToolResult webSearch(JsonObject args) {
        ToolResult res = new ToolResult();
        String query = str(args, "query");
        if (query.isEmpty()) { res.json = errorJson("query 不能为空"); return res; }
        res.status = "正在联网搜索：" + cut(query, 24);
        List<AiWebSearch.Result> results = AiWebSearch.search(query, 5);
        JsonObject out = new JsonObject();
        out.addProperty("ok", !results.isEmpty());
        out.addProperty("query", query);
        JsonArray arr = new JsonArray();
        for (AiWebSearch.Result r : results) {
            JsonObject o = new JsonObject();
            o.addProperty("title", r.title);
            o.addProperty("url", r.url);
            o.addProperty("snippet", r.snippet);
            arr.add(o);
        }
        out.add("results", arr);
        if (results.isEmpty()) {
            out.addProperty("message", "联网搜索暂未获取到结果，请基于已有知识谨慎回答并说明资料有限");
        } else {
            out.addProperty("hint", "回答中请用 Markdown 链接标注参考来源，例如 [标题](url)");
        }
        res.json = out.toString();
        return res;
    }

    private ToolResult navigate(JsonObject args) {
        ToolResult res = new ToolResult();
        res.status = "正在生成页面跳转入口";
        String rawPath = str(args, "path");
        String path = safeSitePath(rawPath);
        if (path == null) {
            res.json = errorJson("路径不合法，仅允许站内路径：" + ALLOWED_PATHS);
            return res;
        }
        String label = str(args, "label");
        if (label.isEmpty()) label = "前往页面";
        label = cut(label.replaceAll("[\\r\\n<>]", " ").trim(), 24);
        if (label.isEmpty()) label = "前往页面";
        Action a = new Action();
        a.label = label;
        a.url = ctx + path;
        res.actions.add(a);
        JsonObject out = new JsonObject();
        out.addProperty("ok", true);
        out.addProperty("label", label);
        out.addProperty("url", ctx + path);
        res.json = out.toString();
        return res;
    }

    private ToolResult getMyLearning() {
        ToolResult res = new ToolResult();
        res.status = "正在读取你的学习数据";
        if (user == null) {
            JsonObject out = new JsonObject();
            out.addProperty("ok", false);
            out.addProperty("needLogin", true);
            out.addProperty("message", "当前用户未登录，无法读取个人学习数据；请提示用户先登录");
            res.json = out.toString();
            return res;
        }
        long uid = user.getId();
        JsonObject out = new JsonObject();
        out.addProperty("ok", true);
        out.addProperty("user", user.getDisplayName());
        out.addProperty("role", user.getRole());
        out.addProperty("stage", user.getStage() == null ? "" : user.getStage());
        out.addProperty("learnedPoemCount", studyService.learnedPoemCount(uid));
        out.addProperty("learnedSeconds", studyService.learnedSeconds(uid));
        out.addProperty("wrongCount", studyService.wrongCount(uid));
        out.addProperty("conqueredWrongCount", studyService.conqueredWrongCount(uid));
        out.addProperty("favoriteCount", studyService.favoriteCount(uid));
        out.addProperty("doingPlanCount", studyService.doingPlanCount(uid));
        out.addProperty("currentStreak", studyService.currentStreak(uid));
        out.addProperty("activeDaysTotal", studyService.activeDaysTotal(uid));

        JsonArray plans = new JsonArray();
        List<StudyPlan> list = studyService.plans(uid);
        if (list != null) {
            int n = 0;
            for (StudyPlan p : list) {
                if (n++ >= 10) break;
                JsonObject o = new JsonObject();
                o.addProperty("id", p.getId());
                o.addProperty("poemId", p.getPoemId());
                o.addProperty("poemTitle", p.getPoemTitle());
                o.addProperty("author", p.getPoemAuthor() == null ? "" : p.getPoemAuthor());
                o.addProperty("targetDate", p.getTargetDateText());
                o.addProperty("status", p.isDone() ? "已背熟" : "进行中");
                o.addProperty("deadline", p.getDeadlineLabel());
                plans.add(o);
            }
        }
        out.add("plans", plans);
        res.json = out.toString();
        return res;
    }

    private ToolResult addStudyPlan(JsonObject args) {
        ToolResult res = new ToolResult();
        if (user == null) {
            JsonObject out = new JsonObject();
            out.addProperty("ok", false);
            out.addProperty("needLogin", true);
            out.addProperty("message", "添加背诵计划需要先登录，请提示用户登录后再试");
            res.json = out.toString();
            return res;
        }
        int poemId = intVal(args, "poem_id", intVal(args, "poemId", 0));
        String title = str(args, "poem_title");
        if (title.isEmpty()) title = str(args, "poemTitle");
        String author = str(args, "author");
        Poem poem = poemId > 0 ? poemService.detail(poemId) : null;
        if (poem == null && !title.isEmpty()) poem = findPoemByTitle(title, author);
        if (poem == null) {
            res.json = errorJson("未找到要加入计划的诗文，请先调用 search_poems 或 get_poem_detail 确认篇目");
            return res;
        }
        String targetDate = str(args, "target_date");
        if (targetDate.isEmpty()) targetDate = str(args, "targetDate");
        if (targetDate.isEmpty()) targetDate = LocalDate.now().plusDays(3).toString();

        res.status = "正在将《" + cut(poem.getTitle(), 16) + "》加入背诵计划";
        JsonObject out = new JsonObject();
        try {
            long planId = studyService.addStudyPlan(user.getId(), poem.getId(), targetDate);
            out.addProperty("ok", true);
            out.addProperty("planId", planId);
            out.addProperty("poemId", poem.getId());
            out.addProperty("poemTitle", poem.getTitle());
            out.addProperty("targetDate", targetDate);
            out.addProperty("message", "已成功加入背诵计划");
            addAction(res, "查看我的背诵计划", ctx + "/mine#plans");
            addAction(res, "打开《" + cut(poem.getTitle(), 16) + "》", ctx + "/detail?id=" + poem.getId());
        } catch (IllegalArgumentException e) {
            out.addProperty("ok", false);
            out.addProperty("message", safeMessage(e));
        } catch (RuntimeException e) {
            out.addProperty("ok", false);
            out.addProperty("message", "保存背诵计划失败，请稍后重试");
        }
        res.json = out.toString();
        return res;
    }

    private void addAction(ToolResult res, String label, String url) {
        Action a = new Action();
        a.label = label;
        a.url = url;
        res.actions.add(a);
    }

    private String safeSitePath(String raw) {
        if (raw == null) return null;
        String p = raw.trim();
        if (p.isEmpty() || p.length() > 300) return null;
        if (!p.startsWith("/") || p.startsWith("//")) return null;
        if (p.contains("..") || p.contains("\\") || p.contains("://")) return null;
        if (p.indexOf('\r') >= 0 || p.indexOf('\n') >= 0 || p.indexOf(' ') >= 0 || p.indexOf('\t') >= 0) return null;
        String pathOnly = p;
        String query = "";
        int qi = p.indexOf('?');
        if (qi >= 0) {
            pathOnly = p.substring(0, qi);
            query = p.substring(qi + 1);
        }
        boolean allowed = false;
        for (String a : ALLOWED_PATHS) {
            if (pathOnly.equals(a) || pathOnly.startsWith(a + "/")) { allowed = true; break; }
        }
        if (!allowed) return null;
        if (!query.isEmpty()) {
            for (String pair : query.split("&")) {
                int eq = pair.indexOf('=');
                if (eq <= 0) return null;
                String key = pair.substring(0, eq);
                String val = pair.substring(eq + 1);
                if (!ALLOWED_QUERY_KEYS.contains(key)) return null;
                if (val.contains("<") || val.contains(">") || val.contains("\"") || val.contains("'") || val.contains("`")) return null;
            }
        }
        return p;
    }

    private static String errorJson(String message) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", false);
        o.addProperty("message", message);
        return o.toString();
    }

    private static String str(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) return "";
        try {
            JsonElement el = o.get(key);
            String s = el.isJsonPrimitive() ? el.getAsString() : el.toString();
            return s == null ? "" : s.trim();
        } catch (Exception e) {
            return "";
        }
    }

    private static int intVal(JsonObject o, String key, int def) {
        String s = str(o, key);
        if (s.isEmpty()) return def;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            try {
                return (int) Double.parseDouble(s);
            } catch (NumberFormatException e2) {
                return def;
            }
        }
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max) + "…";
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String safeMessage(Throwable e) {
        String m = e.getMessage();
        return (m == null || m.trim().isEmpty()) ? "未知错误" : m;
    }
}
