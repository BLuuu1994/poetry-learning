package com.gsw.filter;

import com.gsw.service.SensitiveWordService;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;

/**
 * 敏感词参数包装器：对请求参数值中的 level=1 敏感词替换为「＊」。
 */
public class SensitiveRequestWrapper extends HttpServletRequestWrapper {

    private final SensitiveWordService wordService;

    public SensitiveRequestWrapper(HttpServletRequest request, SensitiveWordService wordService) {
        super(request);
        this.wordService = wordService;
    }

    private String clean(String v) {
        return v == null ? null : wordService.cleanReplaceOnly(v);
    }

    @Override
    public String getParameter(String name) {
        return clean(super.getParameter(name));
    }

    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if (values == null) return null;
        String[] cleaned = new String[values.length];
        for (int i = 0; i < values.length; i++) cleaned[i] = clean(values[i]);
        return cleaned;
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        Map<String, String[]> origin = super.getParameterMap();
        Map<String, String[]> result = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> e : origin.entrySet()) {
            String[] values = e.getValue();
            if (values == null) {
                result.put(e.getKey(), null);
            } else {
                String[] cleaned = new String[values.length];
                for (int i = 0; i < values.length; i++) cleaned[i] = clean(values[i]);
                result.put(e.getKey(), cleaned);
            }
        }
        return result;
    }
}
