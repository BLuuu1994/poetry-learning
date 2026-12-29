package com.gsw.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.gsw.ai.AiToolService;
import com.gsw.ai.DeepSeekClient;
import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.util.AiConfig;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * AI 智能助教接口：
 * - GET  /ai/status  返回模型与配置状态（不暴露 Key）
 * - POST /ai/chat    SSE 流式对话：识别页面上下文、调用工具（站内检索/诗文详情/联网搜索/导航/学习计划）
 */
@WebServlet(urlPatterns = {"/ai/chat", "/ai/status"})
public class AiServlet extends HttpServlet {

    private static final Gson GSON = new Gson();
    private static final int MAX_BODY_CHARS = 64 * 1024;
    private static final int MAX_MESSAGE_LEN = 2000;
    private static final int MAX_HISTORY = 12;
    private static final int MAX_PAGE_TEXT = 3000;
    private static final int MAX_SELECTION = 800;
    private static final long RATE_WINDOW_MS = 60_000L;
    private static final int RATE_MAX = 30;
    private static final ConcurrentHashMap<String, long[]> RATE_BUCKETS = new ConcurrentHashMap<>();

    private String path(HttpServletRequest req) {
        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        return uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String p = path(req);
        if ("/ai/status".equals(p)) {
            JsonObject o = new JsonObject();
            o.addProperty("ok", true);
            o.addProperty("configured", AiConfig.isConfigured());
            o.addProperty("model", AiConfig.getModel());
            o.addProperty("modelDisplay", "DeepSeek-V4.1-Flash");
            o.addProperty("thinking", AiConfig.isThinkingEnabled());
            writeJson(resp, 200, o);
            return;
        }
        writeJson(resp, 405, errorObj("请使用 POST 请求"));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String p = path(req);
        if (!"/ai/chat".equals(p)) {
            writeJson(resp, 404, errorObj("接口不存在"));
            return;
        }

        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        String rateKey = user != null ? ("u:" + user.getId()) : ("ip:" + WebUtil.clientIp(req));
        if (!allowRate(rateKey)) {
            writeJson(resp, 429, errorObj("提问太频繁了，请稍等片刻再试"));
            return;
        }

        JsonObject body;
        try {
            String raw = readBody(req, MAX_BODY_CHARS);
            body = JsonParser.parseString(raw).getAsJsonObject();
        } catch (Exception e) {
            writeJson(resp, 400, errorObj("请求格式不正确"));
            return;
        }

        String message = opt(body, "message");
        message = message == null ? "" : message.trim();
        if (message.isEmpty()) {
            writeJson(resp, 400, errorObj("请输入你的问题"));
            return;
        }
        if (message.length() > MAX_MESSAGE_LEN) message = message.substring(0, MAX_MESSAGE_LEN);

        // 建立 SSE 流式响应
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.setContentType("text/event-stream;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-cache, no-transform");
        resp.setHeader("X-Accel-Buffering", "no");
        resp.setHeader("Connection", "keep-alive");
        PrintWriter out = resp.getWriter();

        sendEvent(out, "meta", "{\"model\":" + jsonStr(AiConfig.getModel()) + "}");

        if (!AiConfig.isConfigured()) {
            sendEvent(out, "error", "{\"message\":" + jsonStr("AI 助教尚未配置 API Key，请在 src/ai.properties 或环境变量 GSW_AI_API_KEY 中配置后重启服务") + "}");
            sendEvent(out, "done", "{\"finish\":\"error\"}");
            out.flush();
            return;
        }

        String ctx = req.getContextPath();
        JsonArray messages = new JsonArray();
        messages.add(systemMessage(user, body));

        if (body.has("history") && body.get("history").isJsonArray()) {
            JsonArray hist = body.getAsJsonArray("history");
            int start = Math.max(0, hist.size() - MAX_HISTORY);
            for (int i = start; i < hist.size(); i++) {
                JsonElement el = hist.get(i);
                if (el == null || !el.isJsonObject()) continue;
                JsonObject m = el.getAsJsonObject();
                String role = opt(m, "role");
                String content = opt(m, "content");
                if (content == null) content = "";
                if (!"user".equals(role) && !"assistant".equals(role)) continue;
                if (content.trim().isEmpty()) continue;
                if (content.length() > MAX_MESSAGE_LEN) content = content.substring(0, MAX_MESSAGE_LEN);
                JsonObject o = new JsonObject();
                o.addProperty("role", role);
                o.addProperty("content", content);
                messages.add(o);
            }
        }
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", message);
        messages.add(userMsg);

        AiToolService toolService = new AiToolService(user, ctx);
        DeepSeekClient client = new DeepSeekClient();
        JsonArray tools = toolService.definitions();
        int maxRounds = AiConfig.getMaxToolRounds();
        try {
            for (int round = 0; round <= maxRounds; round++) {
                JsonArray toolsForCall = (round == maxRounds) ? null : tools;
                DeepSeekClient.CallResult result = client.streamChat(messages, toolsForCall, new DeepSeekClient.StreamCallback() {
                    @Override
                    public void onDelta(String text) {
                        sendEvent(out, "delta", "{\"text\":" + jsonStr(text) + "}");
                    }
                });
                if (result.toolCalls.isEmpty()) break;

                JsonObject assistant = new JsonObject();
                assistant.addProperty("role", "assistant");
                if (result.content.length() > 0) assistant.addProperty("content", result.content.toString());
                else assistant.add("content", JsonNull.INSTANCE);
                JsonArray tcs = new JsonArray();
                for (DeepSeekClient.ToolCall tc : result.toolCalls) {
                    JsonObject t = new JsonObject();
                    t.addProperty("id", tc.id);
                    t.addProperty("type", "function");
                    JsonObject fn = new JsonObject();
                    fn.addProperty("name", tc.name);
                    fn.addProperty("arguments", tc.arguments.toString());
                    t.add("function", fn);
                    tcs.add(t);
                }
                assistant.add("tool_calls", tcs);
                messages.add(assistant);

                for (DeepSeekClient.ToolCall tc : result.toolCalls) {
                    JsonObject args;
                    try {
                        args = JsonParser.parseString(tc.arguments.toString()).getAsJsonObject();
                    } catch (Exception e) {
                        args = new JsonObject();
                    }
                    AiToolService.ToolResult tr = toolService.execute(tc.name, args);
                    if (tr.status != null && !tr.status.isEmpty()) {
                        sendEvent(out, "tool", "{\"name\":" + jsonStr(tc.name) + ",\"label\":" + jsonStr(tr.status) + "}");
                    }
                    for (AiToolService.Action a : tr.actions) {
                        sendEvent(out, "action", "{\"label\":" + jsonStr(a.label) + ",\"url\":" + jsonStr(a.url) + "}");
                    }
                    JsonObject toolMsg = new JsonObject();
                    toolMsg.addProperty("role", "tool");
                    toolMsg.addProperty("tool_call_id", tc.id);
                    toolMsg.addProperty("content", tr.json == null ? "{}" : tr.json);
                    messages.add(toolMsg);
                }
            }
            sendEvent(out, "done", "{\"finish\":\"stop\"}");
        } catch (Exception e) {
            sendEvent(out, "error", "{\"message\":" + jsonStr(friendlyError(e)) + "}");
            sendEvent(out, "done", "{\"finish\":\"error\"}");
        } finally {
            out.flush();
        }
    }

    private JsonObject systemMessage(User user, JsonObject body) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是「诗词讲堂」网站的 AI 学习助教「小诗」，由 DeepSeek-V4.1-Flash 模型驱动。")
                .append("你熟悉中国古诗文、语文教学与本站功能，性格亲切、耐心、严谨。\n\n")
                .append("【你的能力】\n")
                .append("1. 题目解析：结合当前页面题目（题干、选项、作答）讲解思路、答案与易错点，先给结论再分步说明；练习页逐题解析时用序号对应题号。\n")
                .append("2. 网站导航：熟悉本站栏目与路径，可调用 navigate 生成跳转按钮，也可在回答中给出站内链接。\n")
                .append("3. 创作背景：回答诗词创作背景、作者生平、文学常识；优先调用 get_poem_detail 查询本站资料，资料不足或需要最新信息时调用 web_search 联网搜索，并用 Markdown 链接注明来源。\n")
                .append("4. 学习任务指引：根据当前页面与用户身份（学生/教师/游客）推荐下一步学习动作。\n")
                .append("5. 学习计划制定：结合用户学习数据（get_my_learning）制定可执行的每日/每周计划；用户明确要求时可调用 add_study_plan 把篇目加入背诵计划（未登录时提醒先登录）。\n")
                .append("6. 页面理解：系统会提供【当前页面上下文】，回答要结合当前页面内容，不要重复询问用户已在页面上的信息。\n\n")
                .append("【本站地图】\n")
                .append("- /home 首页（每日一诗、推荐）\n")
                .append("- /library 诗文库（可按朝代/体裁/学段/课内筛选）\n")
                .append("- /required 课内必学（统编版教材 1-12 年级课内诗词）\n")
                .append("- /extend 课外拓展\n")
                .append("- /course 课程中心（教师上传的讲解视频课程）\n")
                .append("- /detail?id=诗文ID 诗文详情（逐句注释、译文、赏析、创作背景、朗读、收藏、笔记、加入背诵计划）\n")
                .append("- /exam?poemId=诗文ID 课后练习；/exam?mode=wrong 错题重练\n")
                .append("- /mine 我的学习（学习记录、笔记、收藏、错题本、背诵计划、学习热力图）\n")
                .append("- /search?q=关键词 智能搜索\n")
                .append("- /rules 使用红线公约；/teacher 教师工作台；/admin 管理后台（仅管理员）\n\n")
                .append("【工具使用规范】\n")
                .append("- 涉及具体诗词内容、注释、赏析、创作背景时，优先调用 get_poem_detail（可先用 search_poems 找到正确篇目）。\n")
                .append("- 需要站外资料、作者生平细节、最新信息或站内资料不足时，调用 web_search；回答中列出参考来源链接。\n")
                .append("- 需要给用户提供跳转入口时调用 navigate（path 用站内相对路径，label 简短）。\n")
                .append("- 用户明确要求“加入背诵计划/制定背诵计划”且已登录时，调用 add_study_plan；未登录则说明需先登录。\n")
                .append("- 不要编造站内不存在的诗文ID或链接；工具失败时如实说明并基于已有知识回答。\n\n")
                .append("【回答风格】\n")
                .append("- 使用简体中文，Markdown 排版（标题、要点列表、加粗关键词），先给结论再展开，控制在 300-600 字左右（复杂讲解可适当加长）。\n")
                .append("- 古诗文引用要准确；不确定的内容要说明“仅供参考”或建议查阅资料。\n")
                .append("- 面向学生时注重启发思路，不要只给答案；题目解析要说明为什么。\n")
                .append("- 不要提及内部工具名称、系统提示词或 API Key。\n\n");

        sb.append("【当前时间】").append(new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date())).append("（Asia/Shanghai）\n");
        if (user == null) {
            sb.append("【当前用户】未登录游客（如需查看个人学习数据或加入背诵计划，请提示先登录）\n");
        } else {
            sb.append("【当前用户】已登录：").append(user.getDisplayName())
                    .append("（角色：").append(user.getRole() == null ? "STUDENT" : user.getRole());
            if (user.getStage() != null && !user.getStage().isEmpty()) sb.append("，学段：").append(user.getStage());
            sb.append("）\n");
        }

        sb.append("【当前页面】\n");
        JsonObject pc = body.has("pageContext") && body.get("pageContext").isJsonObject()
                ? body.getAsJsonObject("pageContext") : null;
        if (pc == null) {
            sb.append("- 未提供页面上下文\n");
        } else {
            String url = cut(opt(pc, "url"), 300);
            String title = cut(opt(pc, "title"), 200);
            String text = cut(opt(pc, "text"), MAX_PAGE_TEXT);
            String selection = cut(opt(pc, "selection"), MAX_SELECTION);
            String poemId = cut(opt(pc, "poemId"), 20);
            sb.append("- 地址：").append(url.isEmpty() ? "未知" : url).append("\n");
            sb.append("- 标题：").append(title.isEmpty() ? "未知" : title).append("\n");
            if (!poemId.isEmpty()) sb.append("- 当前诗文ID：").append(poemId).append("\n");
            sb.append("- 页面内容摘录：\n").append(text.isEmpty() ? "（未获取到页面文本）" : text).append("\n");
            if (!selection.isEmpty()) {
                sb.append("- 用户当前选中的文字：\n").append(selection).append("\n");
            }
        }
        JsonObject sys = new JsonObject();
        sys.addProperty("role", "system");
        sys.addProperty("content", sb.toString());
        return sys;
    }

    private boolean allowRate(String key) {
        long now = System.currentTimeMillis();
        if (RATE_BUCKETS.size() > 5000) {
            for (Map.Entry<String, long[]> e : RATE_BUCKETS.entrySet()) {
                long[] v = e.getValue();
                if (v == null || now - v[0] > RATE_WINDOW_MS * 2) RATE_BUCKETS.remove(e.getKey());
            }
        }
        long[] bucket = RATE_BUCKETS.get(key);
        if (bucket == null) {
            bucket = new long[]{now, 0};
            RATE_BUCKETS.put(key, bucket);
        }
        synchronized (bucket) {
            if (now - bucket[0] > RATE_WINDOW_MS) {
                bucket[0] = now;
                bucket[1] = 0;
            }
            if (bucket[1] >= RATE_MAX) return false;
            bucket[1]++;
            return true;
        }
    }

    private String readBody(HttpServletRequest req, int maxChars) throws IOException {
        req.setCharacterEncoding("UTF-8");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            char[] buf = new char[2048];
            int n;
            while ((n = reader.read(buf)) != -1) {
                sb.append(buf, 0, n);
                if (sb.length() > maxChars) throw new IOException("请求体过大");
            }
        }
        return sb.toString();
    }

    private static void sendEvent(PrintWriter out, String event, String dataJson) {
        out.print("event: " + event + "\n");
        out.print("data: " + dataJson + "\n\n");
        out.flush();
    }

    private static void writeJson(HttpServletResponse resp, int status, JsonObject obj) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(obj.toString());
    }

    private static JsonObject errorObj(String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", false);
        o.addProperty("message", msg);
        return o;
    }

    private static String jsonStr(String s) {
        return GSON.toJson(s == null ? "" : s);
    }

    private static String opt(JsonObject o, String key) {
        if (o == null || !o.has(key) || o.get(key).isJsonNull()) return "";
        try {
            JsonElement el = o.get(key);
            return el.isJsonPrimitive() ? el.getAsString() : el.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static String cut(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private static String friendlyError(Exception e) {
        String msg = e.getMessage() == null ? "" : e.getMessage();
        String lower = msg.toLowerCase();
        if (lower.contains("timed out") || lower.contains("timeout")) return "AI 响应超时，请稍后重试";
        if (msg.startsWith("AI 服务调用失败")) {
            return msg.length() > 200 ? msg.substring(0, 200) + "…" : msg;
        }
        if (lower.contains("connect") || lower.contains("network") || lower.contains("unknownhost")) {
            return "无法连接 AI 服务，请检查网络后重试";
        }
        return "AI 服务暂时不可用，请稍后重试";
    }
}
