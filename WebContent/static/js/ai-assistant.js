/* 诗词讲堂 · AI 智能助教悬浮插件（原生 JS，无第三方依赖） */
(function () {
  'use strict';
  if (window.__gswAiAssistantLoaded) return;
  window.__gswAiAssistantLoaded = true;

  var ctx = document.body.getAttribute('data-ctx') || '';
  var HISTORY_KEY = 'gsw_ai_chat_history_v1';
  var TTS_KEY = 'gsw_ai_tts';

  var state = {
    open: false,
    streaming: false,
    listening: false,
    recognition: null,
    abort: null,
    ttsOn: false,
    history: [],
    welcomeShown: false,
    selection: '',
    selectionAt: 0
  };

  try { state.ttsOn = localStorage.getItem(TTS_KEY) === '1'; } catch (e) {}
  try {
    var saved = JSON.parse(sessionStorage.getItem(HISTORY_KEY) || '[]');
    if (Object.prototype.toString.call(saved) === '[object Array]') {
      state.history = saved.slice(-20).filter(function (m) {
        return m && (m.role === 'user' || m.role === 'assistant') && typeof m.content === 'string';
      });
    }
  } catch (e) {}

  var els = {};

  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }

  function notify(msg) {
    var t = document.getElementById('toast');
    if (t) {
      t.textContent = msg;
      t.classList.add('is-show');
      clearTimeout(notify._timer);
      notify._timer = setTimeout(function () { t.classList.remove('is-show'); }, 2600);
    } else {
      setStatus(msg);
    }
  }

  function setStatus(msg) {
    if (els.status) els.status.textContent = msg || '';
  }

  /* ---------- 安全 Markdown 渲染 ---------- */
  function sanitizeHref(raw) {
    var u = String(raw || '').trim();
    if (/^https?:\/\//i.test(u)) return { href: u, external: true };
    if (/^(detail|exam|library|required|extend|course|mine|search|home|rules|teacher|admin|login|register)([?#/]|$)/.test(u)) {
      u = '/' + u;
    }
    if (u.charAt(0) === '/') {
      if (ctx && (u === ctx || u.indexOf(ctx + '/') === 0)) return { href: u, external: false };
      return { href: ctx + u, external: false };
    }
    return null;
  }

  function inlineMd(escaped) {
    var s = escaped;
    s = s.replace(/\[([^\]]+)\]\(([^)\s]+)\)/g, function (m, label, url) {
      var target = sanitizeHref(url);
      if (!target) return label;
      var attrs = target.external ? ' target="_blank" rel="noopener noreferrer"' : '';
      return '<a class="ai-link" href="' + esc(target.href) + '"' + attrs + '>' + label + '</a>';
    });
    s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
    s = s.replace(/\*([^*\n]+)\*/g, '<em>$1</em>');
    s = s.replace(/`([^`]+)`/g, '<code>$1</code>');
    return s;
  }

  function isTableLine(t) {
    return /^\|.*\|$/.test(t);
  }

  function splitTableRow(t) {
    var s = t.trim();
    if (s.charAt(0) === '|') s = s.substring(1);
    if (s.charAt(s.length - 1) === '|') s = s.substring(0, s.length - 1);
    return s.split('|').map(function (c) { return c.trim(); });
  }

  function isTableSep(t) {
    if (!isTableLine(t)) return false;
    return splitTableRow(t).every(function (c) { return /^:?-{2,}:?$/.test(c); });
  }

  function renderTable(rows) {
    var html = '<div class="ai-table-wrap"><table class="ai-table">';
    var bodyRows = [];
    var header = null;
    rows.forEach(function (r) {
      if (isTableSep(r)) return;
      var cells = splitTableRow(r);
      if (!header) header = cells;
      else bodyRows.push(cells);
    });
    if (!header) return '';
    html += '<thead><tr>' + header.map(function (c) { return '<th>' + inlineMd(esc(c)) + '</th>'; }).join('') + '</tr></thead>';
    if (bodyRows.length) {
      html += '<tbody>' + bodyRows.map(function (cells) {
        return '<tr>' + cells.map(function (c) { return '<td>' + inlineMd(esc(c)) + '</td>'; }).join('') + '</tr>';
      }).join('') + '</tbody>';
    }
    html += '</table></div>';
    return html;
  }

  function renderMarkdownBlock(text) {
    var lines = String(text || '').replace(/\r\n/g, '\n').split('\n');
    var out = [];
    var para = [];
    var listType = null;

    function flushPara() {
      if (para.length) {
        out.push('<p>' + para.map(inlineMd).join('<br>') + '</p>');
        para = [];
      }
    }
    function closeList() {
      if (listType) {
        out.push('</' + listType + '>');
        listType = null;
      }
    }
    function openList(type) {
      if (listType !== type) {
        closeList();
        out.push('<' + type + '>');
        listType = type;
      }
    }

    for (var i = 0; i < lines.length; i++) {
      var t = lines[i].trim();
      if (!t) {
        flushPara();
        closeList();
        continue;
      }
      if (isTableLine(t)) {
        flushPara();
        closeList();
        var tableRows = [];
        while (i < lines.length && isTableLine(lines[i].trim())) {
          tableRows.push(lines[i].trim());
          i++;
        }
        i--;
        out.push(renderTable(tableRows));
        continue;
      }
      var m;
      if ((m = t.match(/^(#{1,4})\s+(.*)$/))) {
        flushPara();
        closeList();
        var lvl = Math.min(4, m[1].length) + 1;
        out.push('<h' + lvl + '>' + inlineMd(esc(m[2])) + '</h' + lvl + '>');
        continue;
      }
      if (/^(-{3,}|\*{3,}|_{3,})$/.test(t)) {
        flushPara();
        closeList();
        out.push('<hr>');
        continue;
      }
      if ((m = t.match(/^[-*+]\s+(.*)$/))) {
        flushPara();
        openList('ul');
        out.push('<li>' + inlineMd(esc(m[1])) + '</li>');
        continue;
      }
      if ((m = t.match(/^\d+[.、)]\s*(.*)$/))) {
        flushPara();
        openList('ol');
        out.push('<li>' + inlineMd(esc(m[1])) + '</li>');
        continue;
      }
      if ((m = t.match(/^>\s?(.*)$/))) {
        flushPara();
        closeList();
        out.push('<blockquote>' + inlineMd(esc(m[1])) + '</blockquote>');
        continue;
      }
      para.push(t);
    }
    flushPara();
    closeList();
    return out.join('');
  }

  function renderMarkdown(src) {
    var text = String(src || '').replace(/\r\n/g, '\n');
    var parts = text.split(/```/);
    var html = '';
    for (var i = 0; i < parts.length; i++) {
      if (i % 2 === 1) {
        var code = parts[i].replace(/^[a-zA-Z0-9_+-]*\n/, '');
        html += '<pre class="ai-code"><code>' + esc(code) + '</code></pre>';
      } else {
        html += renderMarkdownBlock(parts[i]);
      }
    }
    return html;
  }

  function typingHtml() {
    return '<span class="ai-typing"><i></i><i></i><i></i></span>';
  }

  /* ---------- 页面内容识别 ---------- */
  function pageLabel() {
    var path = location.pathname;
    if (ctx && path.indexOf(ctx) === 0) path = path.substring(ctx.length);
    var map = {
      '/home': '首页', '/library': '诗文库', '/required': '课内必学', '/extend': '课外拓展',
      '/course': '课程中心', '/course/detail': '课程详情', '/exam': '课后练习',
      '/mine': '我的学习', '/detail': '诗文详情', '/search': '站内搜索',
      '/teacher': '教师工作台', '/admin': '管理后台', '/rules': '使用红线公约',
      '/login': '登录', '/register': '注册'
    };
    if (map[path]) return map[path];
    var title = (document.title || '').split('·')[0].trim();
    return title || '当前页面';
  }

  function collectPageContext() {
    var main = document.getElementById('app') || document.querySelector('main') || document.body;
    var rawText = '';
    try { rawText = main.innerText || main.textContent || ''; } catch (e) {}
    rawText = rawText.replace(/\s+/g, ' ').trim();

    // 练习页补充用户当前作答内容，方便 AI 结合作答解析
    try {
      var answers = [];
      var form = document.getElementById('examForm');
      if (form) {
        Array.prototype.forEach.call(form.querySelectorAll('input[type=radio]:checked'), function (r) {
          var label = r.closest ? r.closest('label') : null;
          var text = label ? label.textContent.replace(/\s+/g, ' ').trim() : r.value;
          answers.push(text.slice(0, 120));
        });
        Array.prototype.forEach.call(form.querySelectorAll('input[type=text], textarea'), function (el) {
          if (el.value && el.value.trim()) answers.push(el.value.trim().slice(0, 160));
        });
      }
      if (answers.length) rawText += ' ［当前作答：' + answers.join('；').slice(0, 600) + '］';
    } catch (e) {}

    var sel = '';
    try {
      sel = (window.getSelection && window.getSelection().toString ? window.getSelection().toString() : '').trim();
    } catch (e) {}
    if (!sel && state.selection && (Date.now() - state.selectionAt < 300000)) {
      sel = state.selection;
    }
    var poemSheet = document.getElementById('poemSheet');
    var h1 = document.querySelector('h1');
    return {
      url: location.pathname + location.search,
      title: (document.title || '').slice(0, 200),
      heading: h1 ? (h1.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 120) : '',
      text: rawText.slice(0, 3000),
      selection: sel.slice(0, 800),
      poemId: poemSheet ? (poemSheet.getAttribute('data-poem-id') || '') : ''
    };
  }

  /* 划选文字时立即缓存，避免点击输入框/发送按钮后浏览器清空选区导致丢失 */
  function captureSelection() {
    try {
      var selection = window.getSelection ? window.getSelection() : null;
      var sel = selection ? String(selection.toString() || '').trim() : '';
      if (!sel) return;
      var anchor = selection.anchorNode;
      var node = anchor && anchor.nodeType === 3 ? anchor.parentNode : anchor;
      if (node && node.closest && node.closest('.ai-panel')) return;
      state.selection = sel.slice(0, 800);
      state.selectionAt = Date.now();
      updateContextLabel();
    } catch (e) {}
  }

  function currentSelection() {
    try {
      var sel = (window.getSelection && window.getSelection().toString ? window.getSelection().toString() : '').trim();
      if (sel) return sel.slice(0, 800);
    } catch (e) {}
    if (state.selection && (Date.now() - state.selectionAt < 300000)) return state.selection;
    return '';
  }

  function updateContextLabel() {
    if (!els.context) return;
    var label = '已识别当前页面：' + pageLabel();
    var sel = currentSelection();
    if (sel) label += ' · 已捕获选中文字（' + sel.length + ' 字）';
    els.context.textContent = label;
  }

  /* ---------- 快捷提问 ---------- */
  function suggestionsForPage() {
    var path = location.pathname;
    if (ctx && path.indexOf(ctx) === 0) path = path.substring(ctx.length);
    if (path.indexOf('/detail') === 0) return ['讲解这首诗', '这首诗的创作背景', '出题考考我', '加入背诵计划'];
    if (path.indexOf('/exam') === 0) return ['解析本页题目', '这道题的解题思路', '错题重练怎么用'];
    if (path.indexOf('/mine') === 0) return ['帮我制定学习计划', '查看我的学习数据', '推荐下一步学什么'];
    if (path.indexOf('/library') === 0 || path.indexOf('/required') === 0 || path.indexOf('/extend') === 0) {
      return ['推荐适合我的诗词', '帮我制定背诵计划', '怎么筛选课内诗词'];
    }
    if (path.indexOf('/course') === 0) return ['有哪些课程推荐', '怎么上传课程', '给我学习路径指引'];
    if (path.indexOf('/search') === 0) return ['怎么快速找到想学的诗', '推荐一首名篇并讲解', '帮我制定学习计划'];
    return ['怎么使用这个网站', '帮我制定学习计划', '推荐一首诗并讲解', '查一首诗的创作背景'];
  }

  function renderSuggestions() {
    if (!els.suggest) return;
    els.suggest.innerHTML = '';
    suggestionsForPage().forEach(function (text) {
      var b = document.createElement('button');
      b.type = 'button';
      b.className = 'ai-suggest-btn';
      b.textContent = text;
      b.addEventListener('click', function () {
        sendMessage(text);
      });
      els.suggest.appendChild(b);
    });
  }

  /* ---------- 消息渲染 ---------- */
  function scrollBottom() {
    if (!els.messages) return;
    els.messages.scrollTop = els.messages.scrollHeight;
  }

  function createMessage(role, content, opts) {
    opts = opts || {};
    var wrap = document.createElement('div');
    wrap.className = 'ai-msg ai-msg-' + role;

    var roleEl = document.createElement('div');
    roleEl.className = 'ai-msg-role';
    roleEl.textContent = role === 'user' ? '我' : '小诗';

    var toolsEl = document.createElement('div');
    toolsEl.className = 'ai-msg-tools';

    var bodyEl = document.createElement('div');
    bodyEl.className = 'ai-msg-body';

    var actionsEl = document.createElement('div');
    actionsEl.className = 'ai-msg-actions';

    wrap.appendChild(roleEl);
    if (role === 'assistant') wrap.appendChild(toolsEl);
    wrap.appendChild(bodyEl);
    if (role === 'assistant') wrap.appendChild(actionsEl);

    if (role === 'user') {
      bodyEl.textContent = content || '';
    } else if (opts.streaming) {
      bodyEl.innerHTML = typingHtml();
    } else {
      bodyEl.innerHTML = renderMarkdown(content || '');
    }

    els.messages.appendChild(wrap);
    scrollBottom();
    return { el: wrap, body: bodyEl, tools: toolsEl, actions: actionsEl };
  }

  function welcomeText() {
    return '你好，我是 **诗词讲堂 AI 助教「小诗」**。\n\n' +
      '我可以帮你：\n' +
      '- **解析题目**：结合当前页面的题干与你的作答，讲解思路、答案与易错点\n' +
      '- **讲解诗文 / 查创作背景**：优先查站内资料，不足时自动联网搜索并标注来源\n' +
      '- **网站使用导航**：介绍各栏目用法，并给出可点击的跳转按钮\n' +
      '- **指引学习任务 / 制定学习计划**：结合你的学习数据安排任务，还能把篇目加入背诵计划\n\n' +
      '我已自动识别你当前打开的页面；你也可以先**划选页面上的文字**再提问，或点击输入框旁的麦克风**语音提问**。';
  }

  function showWelcome() {
    if (state.welcomeShown) return;
    state.welcomeShown = true;
    createMessage('assistant', welcomeText(), {});
  }

  function renderHistory() {
    els.messages.innerHTML = '';
    state.welcomeShown = false;
    if (!state.history.length) {
      showWelcome();
      return;
    }
    state.history.forEach(function (m) {
      createMessage(m.role, m.content, {});
    });
    scrollBottom();
  }

  function addToolChip(msg, label) {
    if (!msg || !msg.tools) return;
    var chip = document.createElement('span');
    chip.className = 'ai-tool-chip';
    chip.textContent = label || '正在调用工具…';
    msg.tools.appendChild(chip);
    scrollBottom();
  }

  function markToolsDone(msg) {
    if (!msg || !msg.tools) return;
    Array.prototype.forEach.call(msg.tools.querySelectorAll('.ai-tool-chip'), function (c) {
      c.classList.add('is-done');
    });
  }

  function addActionButton(msg, action) {
    if (!msg || !action || !action.url || !action.label) return;
    var target = sanitizeHref(action.url);
    if (!target) return;
    var a = document.createElement('a');
    a.className = 'ai-action-btn';
    a.href = target.href;
    a.textContent = action.label + ' →';
    if (target.external) {
      a.target = '_blank';
      a.rel = 'noopener noreferrer';
    }
    msg.actions.appendChild(a);
    scrollBottom();
  }

  function saveHistory() {
    try { sessionStorage.setItem(HISTORY_KEY, JSON.stringify(state.history.slice(-20))); } catch (e) {}
  }

  function trimHistory() {
    if (state.history.length > 20) state.history = state.history.slice(-20);
  }

  /* ---------- SSE 流式对话 ---------- */
  function handleEventChunk(chunk, handlers) {
    var ev = 'message';
    var dataLines = [];
    chunk.split('\n').forEach(function (line) {
      line = line.replace(/\r$/, '');
      if (line.indexOf('event:') === 0) ev = line.slice(6).trim();
      else if (line.indexOf('data:') === 0) dataLines.push(line.slice(5).trim());
    });
    if (!dataLines.length) return;
    var data;
    try { data = JSON.parse(dataLines.join('\n')); } catch (e) { return; }
    if (handlers[ev]) handlers[ev](data);
  }

  function streamChat(payload, handlers) {
    var csrfMeta = document.querySelector('meta[name="csrf-token"]');
    var csrf = csrfMeta ? csrfMeta.content : '';
    state.abort = (typeof AbortController !== 'undefined') ? new AbortController() : null;
    var fetchOpts = {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json;charset=UTF-8',
        'Accept': 'text/event-stream',
        'X-CSRF-Token': csrf,
        'X-Requested-With': 'XMLHttpRequest'
      },
      body: JSON.stringify(payload)
    };
    if (state.abort) fetchOpts.signal = state.abort.signal;

    return fetch(ctx + '/ai/chat', fetchOpts).then(function (resp) {
      if (!resp.ok) {
        return resp.text().then(function (txt) {
          var msg = '请求失败（HTTP ' + resp.status + '）';
          try {
            var j = JSON.parse(txt);
            if (j && j.message) msg = j.message;
          } catch (e) {}
          throw new Error(msg);
        });
      }
      if (!resp.body || !resp.body.getReader) {
        return resp.text().then(function (full) {
          full.replace(/\r\n/g, '\n').split('\n\n').forEach(function (c) {
            if (c.trim()) handleEventChunk(c, handlers);
          });
        });
      }
      var reader = resp.body.getReader();
      var decoder = new TextDecoder('utf-8');
      var buf = '';
      function pump() {
        return reader.read().then(function (r) {
          if (r.done) {
            if (buf.trim()) handleEventChunk(buf, handlers);
            return;
          }
          buf += decoder.decode(r.value, { stream: true });
          buf = buf.replace(/\r\n/g, '\n');
          var idx;
          while ((idx = buf.indexOf('\n\n')) >= 0) {
            var chunk = buf.slice(0, idx);
            buf = buf.slice(idx + 2);
            if (chunk.trim()) handleEventChunk(chunk, handlers);
          }
          return pump();
        });
      }
      return pump();
    });
  }

  function finishStreaming() {
    state.streaming = false;
    state.abort = null;
    setStatus('');
    updateSendBtn();
  }

  function updateSendBtn() {
    if (!els.send) return;
    els.send.disabled = state.streaming;
    els.send.textContent = state.streaming ? '生成中…' : '发送';
  }

  function sendMessage(text) {
    text = String(text == null ? '' : text).trim();
    if (!text || state.streaming) return;
    if (text.length > 1000) text = text.slice(0, 1000);
    if (state.listening) stopRecognition();
    if (state.ttsOn) stopSpeaking();

    state.streaming = true;
    updateSendBtn();
    if (els.input) els.input.value = '';
    autoResize();
    setStatus('正在思考…');

    var historyPayload = state.history.slice(-12);
    var pageContext = collectPageContext();
    state.selection = '';
    state.selectionAt = 0;
    updateContextLabel();
    createMessage('user', text, {});
    state.history.push({ role: 'user', content: text });
    trimHistory();
    saveHistory();

    var msg = createMessage('assistant', '', { streaming: true });
    var raw = '';
    var renderPending = false;

    function renderRaw() {
      renderPending = false;
      if (!raw) return;
      msg.body.innerHTML = renderMarkdown(raw);
      scrollBottom();
    }

    var payload = { message: text, history: historyPayload, pageContext: pageContext };

    streamChat(payload, {
      meta: function () {},
      tool: function (d) {
        if (!d) return;
        addToolChip(msg, d.label || '正在调用工具…');
        setStatus(d.label || '正在调用工具…');
      },
      action: function (d) {
        addActionButton(msg, d);
      },
      delta: function (d) {
        if (!d || typeof d.text !== 'string') return;
        raw += d.text;
        if (!renderPending) {
          renderPending = true;
          if (typeof requestAnimationFrame === 'function') requestAnimationFrame(renderRaw);
          else setTimeout(renderRaw, 16);
        }
      },
      done: function () {
        if (!raw) raw = '（没有返回内容，请稍后再试）';
        msg.body.innerHTML = renderMarkdown(raw);
        markToolsDone(msg);
        state.history.push({ role: 'assistant', content: raw });
        trimHistory();
        saveHistory();
        finishStreaming();
        scrollBottom();
        if (state.ttsOn) speak(raw);
      },
      error: function (d) {
        var errText = (d && d.message) ? d.message : 'AI 服务暂时不可用，请稍后重试';
        raw += (raw ? '\n\n' : '') + '> 提示：' + errText;
        msg.body.innerHTML = renderMarkdown(raw);
        markToolsDone(msg);
        state.history.push({ role: 'assistant', content: raw });
        trimHistory();
        saveHistory();
        finishStreaming();
        scrollBottom();
      }
    }).catch(function (err) {
      if (err && err.name === 'AbortError') {
        finishStreaming();
        return;
      }
      var errText = (err && err.message) ? err.message : '网络异常，请稍后重试';
      raw += (raw ? '\n\n' : '') + '> 提示：' + errText;
      msg.body.innerHTML = renderMarkdown(raw);
      markToolsDone(msg);
      if (raw) {
        state.history.push({ role: 'assistant', content: raw });
        trimHistory();
        saveHistory();
      }
      finishStreaming();
      scrollBottom();
    });
  }

  /* ---------- 语音识别（Web Speech API） ---------- */
  function stopRecognition() {
    state.listening = false;
    if (els.mic) els.mic.classList.remove('is-listening');
    setStatus('');
    if (state.recognition) {
      try { state.recognition.stop(); } catch (e) {}
    }
  }

  function initVoice() {
    var SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) {
      els.mic.classList.add('is-unsupported');
      els.mic.title = '当前浏览器不支持语音识别（建议使用 Chrome / Edge）';
      els.mic.addEventListener('click', function () {
        notify('当前浏览器不支持语音识别，请使用 Chrome 或 Edge 浏览器');
      });
      return;
    }
    els.mic.addEventListener('click', function () {
      if (state.listening) {
        stopRecognition();
        return;
      }
      try {
        var rec = new SR();
        rec.lang = 'zh-CN';
        rec.interimResults = true;
        rec.continuous = false;
        rec.maxAlternatives = 1;
        var baseText = els.input.value ? els.input.value.trim() : '';
        if (baseText) baseText += ' ';

        rec.onstart = function () {
          state.listening = true;
          els.mic.classList.add('is-listening');
          setStatus('正在聆听，请说话…');
        };
        rec.onresult = function (e) {
          var interim = '';
          var finalText = '';
          for (var i = e.resultIndex; i < e.results.length; i++) {
            var t = e.results[i][0] ? e.results[i][0].transcript : '';
            if (e.results[i].isFinal) finalText += t;
            else interim += t;
          }
          els.input.value = (baseText + finalText + interim).slice(0, 1000);
          autoResize();
        };
        rec.onerror = function (e) {
          var map = {
            'not-allowed': '麦克风权限被拒绝，请在浏览器地址栏允许使用麦克风',
            'service-not-allowed': '当前环境禁止语音识别服务',
            'no-speech': '没有检测到语音，请再试一次',
            'audio-capture': '未找到可用的麦克风设备',
            'network': '语音识别需要联网，请检查网络连接',
            'aborted': ''
          };
          var m = map[e.error] !== undefined ? map[e.error] : ('语音识别出错：' + e.error);
          if (m) {
            setStatus(m);
            notify(m);
          }
        };
        rec.onend = function () {
          state.listening = false;
          els.mic.classList.remove('is-listening');
          if (state.recognition === rec) state.recognition = null;
          if (els.status && els.status.textContent.indexOf('正在聆听') === 0) setStatus('');
        };
        state.recognition = rec;
        rec.start();
      } catch (err) {
        notify('语音识别启动失败：' + (err && err.message ? err.message : '未知错误'));
      }
    });
  }

  /* ---------- 语音朗读回复 ---------- */
  function stopSpeaking() {
    try { if ('speechSynthesis' in window) window.speechSynthesis.cancel(); } catch (e) {}
  }

  function speak(markdown) {
    if (!('speechSynthesis' in window)) return;
    try {
      stopSpeaking();
      var clean = String(markdown || '')
        .replace(/```[\s\S]*?```/g, ' ')
        .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
        .replace(/https?:\/\/\S+/g, ' ')
        .replace(/[#*`>_~|]/g, ' ')
        .replace(/\s+/g, ' ')
        .trim();
      if (!clean) return;
      if (clean.length > 600) clean = clean.slice(0, 600) + '……';
      var u = new SpeechSynthesisUtterance(clean);
      u.lang = 'zh-CN';
      u.rate = 1.0;
      window.speechSynthesis.speak(u);
    } catch (e) {}
  }

  function updateTtsBtn() {
    if (!els.tts) return;
    els.tts.classList.toggle('is-on', state.ttsOn);
    els.tts.setAttribute('aria-pressed', String(state.ttsOn));
    els.tts.title = state.ttsOn ? '朗读回复：开' : '朗读回复：关';
  }

  /* ---------- 面板交互 ---------- */
  function openPanel() {
    if (state.open) return;
    state.open = true;
    els.panel.hidden = false;
    els.fab.setAttribute('aria-expanded', 'true');
    updateContextLabel();
    renderSuggestions();
    if (!els.messages.children.length) renderHistory();
    scrollBottom();
    setTimeout(function () { try { els.input.focus(); } catch (e) {} }, 60);
  }

  function closePanel() {
    if (!state.open) return;
    state.open = false;
    els.panel.hidden = true;
    els.fab.setAttribute('aria-expanded', 'false');
    if (state.listening) stopRecognition();
  }

  function clearConversation() {
    if (state.abort) {
      try { state.abort.abort(); } catch (e) {}
    }
    state.streaming = false;
    state.abort = null;
    stopSpeaking();
    state.history = [];
    state.welcomeShown = false;
    try { sessionStorage.removeItem(HISTORY_KEY); } catch (e) {}
    els.messages.innerHTML = '';
    showWelcome();
    updateSendBtn();
    setStatus('');
    updateContextLabel();
  }

  function autoResize() {
    if (!els.input) return;
    els.input.style.height = 'auto';
    var h = Math.min(110, Math.max(38, els.input.scrollHeight));
    els.input.style.height = h + 'px';
  }

  function buildUi() {
    var root = document.createElement('div');
    root.className = 'ai-fab-wrap';
    root.innerHTML =
      '<button class="ai-fab" type="button" aria-label="打开 AI 智能助教" aria-expanded="false">' +
        '<span class="ai-fab-dot" aria-hidden="true"></span>' +
        '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">' +
          '<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Z"/>' +
          '<path d="M18.5 15.5l.8 2.2 2.2.8-2.2.8-.8 2.2-.8-2.2-2.2-.8 2.2-.8.8-2.2Z"/>' +
        '</svg>' +
        '<span>问 AI</span>' +
      '</button>' +
      '<section class="ai-panel" role="dialog" aria-label="诗词 AI 智能助教" hidden>' +
        '<header class="ai-head">' +
          '<div class="ai-brand">' +
            '<span class="ai-seal" aria-hidden="true">詩</span>' +
            '<div>' +
              '<strong>诗词 AI 助教 · 小诗</strong>' +
              '<em>DeepSeek-V4.1-Flash · 识页 · 语音 · 联网</em>' +
            '</div>' +
          '</div>' +
          '<div class="ai-head-actions">' +
            '<button class="ai-icon-btn" type="button" data-ai-tts title="朗读回复：关" aria-label="朗读回复开关" aria-pressed="false">' +
              '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M4 9v6h4l5 4V5L8 9H4Z"/><path d="M16.5 8.5a5 5 0 0 1 0 7"/><path d="M19 6a8.5 8.5 0 0 1 0 12"/></svg>' +
            '</button>' +
            '<button class="ai-icon-btn" type="button" data-ai-clear title="新对话" aria-label="清空对话">' +
              '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M4 12a8 8 0 1 0 2.5-5.8"/><path d="M4 4v5h5"/></svg>' +
            '</button>' +
            '<button class="ai-icon-btn" type="button" data-ai-close title="收起" aria-label="收起">' +
              '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>' +
            '</button>' +
          '</div>' +
        '</header>' +
        '<div class="ai-context-bar">' +
          '<span class="ai-dot" aria-hidden="true"></span>' +
          '<span class="ai-context-text" data-ai-context>正在识别当前页面…</span>' +
        '</div>' +
        '<div class="ai-messages" data-ai-messages aria-live="polite"></div>' +
        '<div class="ai-suggest" data-ai-suggest></div>' +
        '<form class="ai-input-bar" data-ai-form>' +
          '<textarea data-ai-input rows="1" maxlength="1000" placeholder="问问小诗：讲解本页、解析题目、查创作背景、制定学习计划…"></textarea>' +
          '<button class="ai-mic-btn" type="button" data-ai-mic title="语音输入" aria-label="语音输入">' +
            '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0"/><path d="M12 18v3M9 21h6"/></svg>' +
          '</button>' +
          '<button class="ai-send-btn" type="submit" data-ai-send>发送</button>' +
        '</form>' +
        '<div class="ai-foot-hint">' +
          '<span>Enter 发送 · Shift+Enter 换行 · 可先划选页面文字再提问</span>' +
          '<span data-ai-status aria-live="polite"></span>' +
        '</div>' +
      '</section>';
    document.body.appendChild(root);

    els.fab = root.querySelector('.ai-fab');
    els.panel = root.querySelector('.ai-panel');
    els.messages = root.querySelector('[data-ai-messages]');
    els.suggest = root.querySelector('[data-ai-suggest]');
    els.context = root.querySelector('[data-ai-context]');
    els.form = root.querySelector('[data-ai-form]');
    els.input = root.querySelector('[data-ai-input]');
    els.mic = root.querySelector('[data-ai-mic]');
    els.send = root.querySelector('[data-ai-send]');
    els.status = root.querySelector('[data-ai-status]');
    els.tts = root.querySelector('[data-ai-tts]');
    els.clear = root.querySelector('[data-ai-clear]');
    els.close = root.querySelector('[data-ai-close]');
  }

  function init() {
    buildUi();
    updateTtsBtn();

    els.fab.addEventListener('click', function () {
      if (state.open) closePanel();
      else openPanel();
    });
    els.close.addEventListener('click', closePanel);
    els.clear.addEventListener('click', clearConversation);

    els.tts.addEventListener('click', function () {
      state.ttsOn = !state.ttsOn;
      try { localStorage.setItem(TTS_KEY, state.ttsOn ? '1' : '0'); } catch (e) {}
      updateTtsBtn();
      if (!state.ttsOn) stopSpeaking();
      notify(state.ttsOn ? '已开启朗读回复' : '已关闭朗读回复');
    });

    els.form.addEventListener('submit', function (e) {
      e.preventDefault();
      sendMessage(els.input.value);
    });

    els.input.addEventListener('input', autoResize);
    els.input.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' && !e.shiftKey && !e.isComposing && e.keyCode !== 229) {
        e.preventDefault();
        sendMessage(els.input.value);
      }
    });
    els.input.addEventListener('focus', updateContextLabel);
    els.messages.addEventListener('mouseup', function () {
      setTimeout(updateContextLabel, 0);
    });
    document.addEventListener('selectionchange', captureSelection);
    document.addEventListener('mouseup', captureSelection);
    document.addEventListener('keyup', captureSelection);

    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && state.open) closePanel();
    });

    initVoice();

    // 首次恢复会话历史或展示欢迎语
    if (state.history.length) renderHistory();
    updateContextLabel();
    renderSuggestions();
    updateSendBtn();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
