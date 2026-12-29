package com.gsw.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.gsw.util.AiConfig;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * DeepSeek Chat Completions 流式客户端（OpenAI 兼容协议）。
 * 支持 SSE 增量文本回调与 tool_calls 增量累积。
 */
public class DeepSeekClient {

    public interface StreamCallback {
        void onDelta(String text);
    }

    public static class ToolCall {
        public String id = "";
        public String name = "";
        public final StringBuilder arguments = new StringBuilder();
    }

    public static class CallResult {
        public final StringBuilder content = new StringBuilder();
        public final List<ToolCall> toolCalls = new ArrayList<>();
        public String finishReason = "";
    }

    public CallResult streamChat(JsonArray messages, JsonArray tools, StreamCallback callback) throws IOException {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", AiConfig.getModel());
        payload.add("messages", messages);
        payload.addProperty("stream", true);
        payload.addProperty("max_tokens", AiConfig.getMaxTokens());
        payload.addProperty("temperature", AiConfig.getTemperature());

        // 思考模式开关：默认关闭以降低首字延迟；开启时使用低档推理强度
        JsonObject thinking = new JsonObject();
        if (AiConfig.isThinkingEnabled()) {
            thinking.addProperty("type", "enabled");
            payload.add("thinking", thinking);
            payload.addProperty("reasoning_effort", "low");
        } else {
            thinking.addProperty("type", "disabled");
            payload.add("thinking", thinking);
        }
        if (tools != null && tools.size() > 0) {
            payload.add("tools", tools);
            payload.addProperty("tool_choice", "auto");
        }

        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(AiConfig.getBaseUrl() + "/chat/completions");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(AiConfig.getTimeoutSeconds() * 1000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bearer " + AiConfig.getApiKey());
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "text/event-stream");
            conn.setRequestProperty("Cache-Control", "no-cache");

            byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }

            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) {
                String err = readAll(conn.getErrorStream());
                throw new IOException(extractErrorMessage(status, err));
            }
            in = conn.getInputStream();
            CallResult result = new CallResult();
            Map<Integer, ToolCall> toolMap = new TreeMap<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || !trimmed.startsWith("data:")) continue;
                    String data = trimmed.substring(5).trim();
                    if (data.isEmpty()) continue;
                    if ("[DONE]".equals(data)) break;
                    JsonObject chunk;
                    try {
                        chunk = JsonParser.parseString(data).getAsJsonObject();
                    } catch (Exception ignored) {
                        continue;
                    }
                    JsonArray choices = chunk.has("choices") && chunk.get("choices").isJsonArray()
                            ? chunk.getAsJsonArray("choices") : null;
                    if (choices == null || choices.size() == 0) continue;
                    JsonElement choiceEl = choices.get(0);
                    if (choiceEl == null || !choiceEl.isJsonObject()) continue;
                    JsonObject choice = choiceEl.getAsJsonObject();

                    String finish = optString(choice, "finish_reason");
                    if (finish != null && !finish.isEmpty()) result.finishReason = finish;

                    if (!choice.has("delta") || !choice.get("delta").isJsonObject()) continue;
                    JsonObject delta = choice.getAsJsonObject("delta");

                    String content = optString(delta, "content");
                    if (content != null && !content.isEmpty()) {
                        result.content.append(content);
                        if (callback != null) callback.onDelta(content);
                    }

                    if (delta.has("tool_calls") && delta.get("tool_calls").isJsonArray()) {
                        JsonArray tcs = delta.getAsJsonArray("tool_calls");
                        for (JsonElement el : tcs) {
                            if (el == null || !el.isJsonObject()) continue;
                            JsonObject tc = el.getAsJsonObject();
                            int idx = tc.has("index") && !tc.get("index").isJsonNull() ? tc.get("index").getAsInt() : 0;
                            ToolCall acc = toolMap.get(idx);
                            if (acc == null) {
                                acc = new ToolCall();
                                toolMap.put(idx, acc);
                            }
                            String id = optString(tc, "id");
                            if (id != null && !id.isEmpty()) acc.id = id;
                            if (tc.has("function") && tc.get("function").isJsonObject()) {
                                JsonObject fn = tc.getAsJsonObject("function");
                                String name = optString(fn, "name");
                                if (name != null && !name.isEmpty() && !name.equals(acc.name)) acc.name += name;
                                String args = optString(fn, "arguments");
                                if (args != null && !args.isEmpty()) acc.arguments.append(args);
                            }
                        }
                    }
                }
            }
            result.toolCalls.addAll(toolMap.values());
            return result;
        } finally {
            if (in != null) { try { in.close(); } catch (IOException ignored) {} }
            if (conn != null) conn.disconnect();
        }
    }

    private static String optString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return null;
        try {
            return obj.get(key).getAsString();
        } catch (Exception e) {
            return null;
        }
    }

    private static String readAll(InputStream in) {
        if (in == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null && sb.length() < 2000) sb.append(line);
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    private static String extractErrorMessage(int status, String body) {
        if (body != null && !body.isEmpty()) {
            try {
                JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
                if (obj.has("error") && obj.get("error").isJsonObject()) {
                    String msg = optString(obj.getAsJsonObject("error"), "message");
                    if (msg != null && !msg.isEmpty()) {
                        return "AI 服务调用失败（" + status + "）：" + msg;
                    }
                }
            } catch (Exception ignored) {}
        }
        return "AI 服务调用失败（HTTP " + status + "）";
    }
}
