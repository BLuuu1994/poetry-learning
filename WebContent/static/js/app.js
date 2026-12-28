/* 诗词讲堂 · 前端交互（原生 ES6，无框架） */
(function () {
  'use strict';

  var ctx = document.body.getAttribute('data-ctx') || '';
  var toastTimer = null;

  function toast(msg, accent) {
    var el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.toggle('is-accent', !!accent);
    el.classList.add('is-show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { el.classList.remove('is-show'); }, 2400);
  }

  /* ---------- 诗文详情：逐句高亮 / 注释开关 / 朗读 / 学习进度 ---------- */
  function initDetail() {
    var sheet = document.getElementById('poemSheet');
    if (!sheet) return;
    var poemId = sheet.getAttribute('data-poem-id');
    var logged = sheet.getAttribute('data-logged') === 'true';
    var items = Array.prototype.slice.call(document.querySelectorAll('#lineList .line-item'));
    var fill = document.getElementById('detailProgressFill');
    var text = document.getElementById('detailProgressText');

    function updateProgress(percent) {
      if (fill) fill.style.width = percent + '%';
      if (text) text.textContent = '已学 ' + percent + '%';
    }

    function activate(item, idx) {
      items.forEach(function (x) { x.classList.remove('is-active'); });
      item.classList.add('is-active');
      if (!logged) {
        toast('登录后可记录学习进度');
        return;
      }
      var body = new URLSearchParams();
      body.append('poemId', poemId);
      body.append('line', idx);
      var csrfMeta = document.querySelector('meta[name="csrf-token"]');
      var headers = { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' };
      if (csrfMeta && csrfMeta.content) headers['X-CSRF-Token'] = csrfMeta.content;
      fetch(ctx + '/learning', {
        method: 'POST',
        headers: headers,
        body: body.toString()
      }).then(function (r) { return r.json(); }).then(function (data) {
        if (data && data.ok) {
          updateProgress(data.progress);
        } else if (data && data.needLogin) {
          toast('登录后可记录学习进度');
        }
      }).catch(function () { /* 忽略网络错误，不打断阅读 */ });
    }

    items.forEach(function (item, idx) {
      item.addEventListener('click', function () { activate(item, idx); });
      item.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          activate(item, idx);
        }
      });
    });

    var toggle = document.getElementById('toggleNote');
    try {
      var savedNotes = localStorage.getItem('gsw_poem_notes_hidden');
      if (savedNotes === '1') {
        sheet.classList.add('hide-notes');
        if (toggle) toggle.setAttribute('aria-pressed', 'false');
      }
      var savedFont = localStorage.getItem('gsw_poem_font');
      if (savedFont === 'lg' || savedFont === 'xl') sheet.classList.add('font-' + savedFont);
    } catch (e) {}
    if (toggle) {
      toggle.addEventListener('click', function () {
        var hidden = sheet.classList.toggle('hide-notes');
        toggle.setAttribute('aria-pressed', String(!hidden));
        try { localStorage.setItem('gsw_poem_notes_hidden', hidden ? '1' : '0'); } catch (e) {}
      });
    }

    // 正文字号 A- / A / A+ 记忆
    document.querySelectorAll('[data-font-size]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var size = btn.getAttribute('data-font-size');
        sheet.classList.remove('font-lg', 'font-xl');
        if (size === 'lg' || size === 'xl') sheet.classList.add('font-' + size);
        try { localStorage.setItem('gsw_poem_font', size); } catch (e) {}
      });
    });

    /* ---------- 句级朗读引擎：逐句 utterance 驱动高亮、跟读留白、单句循环 ---------- */
    var lines = items.map(function (it) {
      var t = it.querySelector('.line-text');
      return t ? t.textContent.trim() : '';
    });
    var ttsBar = document.getElementById('ttsBar');
    var playBtn = document.getElementById('ttsPlayPause');
    var stopBtn = document.getElementById('ttsStop');
    var prevBtn = document.getElementById('ttsPrev');
    var nextBtn = document.getElementById('ttsNext');
    var rateSel = document.getElementById('ttsRate');
    var followBtn = document.getElementById('ttsFollow');
    var loopBtn = document.getElementById('ttsLoopLine');
    var statusEl = document.getElementById('ttsStatus');
    var readBtn = document.getElementById('readAloudBtn');

    var state = 'idle'; // idle | playing | paused
    var curIdx = 0;
    var sessionId = 0;
    var timer = null;
    var followMode = false;
    var loopLine = false;
    var singleOnly = false;
    var hasTts = ('speechSynthesis' in window) && ('SpeechSynthesisUtterance' in window);

    function setStatus(msg) { if (statusEl) statusEl.textContent = msg; }
    function clearReading() { items.forEach(function (it) { it.classList.remove('is-reading'); }); }
    function highlightReading(idx) {
      clearReading();
      if (items[idx]) {
        items[idx].classList.add('is-reading');
        try { items[idx].scrollIntoView({ behavior: 'smooth', block: 'center' }); } catch (e) { items[idx].scrollIntoView(); }
      }
    }

    function hardStopAudio() {
      sessionId++;
      clearTimeout(timer);
      if (hasTts) { try { window.speechSynthesis.cancel(); } catch (e) {} }
    }

    function speakCurrent() {
      if (curIdx >= lines.length || !lines[curIdx]) {
        hardStopAudio();
        state = 'idle';
        clearReading();
        if (playBtn) playBtn.textContent = '播放朗读';
        setStatus('本篇朗读完毕（共 ' + lines.length + ' 句）');
        return;
      }
      var sid = sessionId;
      highlightReading(curIdx);
      setStatus('朗读中 · 第 ' + (curIdx + 1) + ' / ' + lines.length + ' 句');
      var u = new SpeechSynthesisUtterance(lines[curIdx]);
      u.lang = 'zh-CN';
      u.rate = rateSel ? (parseFloat(rateSel.value) || 0.85) : 0.85;
      u.onend = function () {
        if (sid !== sessionId || state !== 'playing') return;
        if (loopLine && !singleOnly) {
          speakCurrent();
        } else if (singleOnly) {
          hardStopAudio();
          state = 'idle';
          if (playBtn) playBtn.textContent = '播放朗读';
          setStatus('第 ' + (curIdx + 1) + ' 句朗读完毕');
        } else if (followMode) {
          var rate = rateSel ? (parseFloat(rateSel.value) || 0.85) : 0.85;
          var delay = Math.min(12000, Math.max(1500, lines[curIdx].length * 300 / rate));
          setStatus('跟读留白 · 请大声跟读第 ' + (curIdx + 1) + ' 句…');
          timer = setTimeout(function () {
            if (sid !== sessionId || state !== 'playing') return;
            curIdx++;
            speakCurrent();
          }, delay);
        } else {
          curIdx++;
          speakCurrent();
        }
      };
      try { window.speechSynthesis.speak(u); } catch (e) { toast('浏览器语音合成启动失败'); }
    }

    function startOrResume(fromIdx) {
      if (!hasTts) { toast('当前浏览器不支持语音朗读，建议使用 Chrome / Edge'); return; }
      if (typeof fromIdx === 'number') curIdx = fromIdx;
      if (curIdx >= lines.length) curIdx = 0;
      hardStopAudio();
      state = 'playing';
      if (playBtn) playBtn.textContent = '暂停';
      speakCurrent();
    }

    function pauseTts() {
      if (state !== 'playing') return;
      hardStopAudio();
      state = 'paused';
      if (playBtn) playBtn.textContent = '继续朗读';
      setStatus('已暂停 · 停在第 ' + (curIdx + 1) + ' 句');
    }

    function stopTts() {
      hardStopAudio();
      state = 'idle';
      curIdx = 0;
      clearReading();
      if (playBtn) playBtn.textContent = '播放朗读';
      setStatus('就绪 · 共 ' + lines.length + ' 句');
    }

    if (playBtn) playBtn.addEventListener('click', function () {
      if (state === 'playing') pauseTts();
      else { singleOnly = false; startOrResume(state === 'idle' ? 0 : curIdx); }
    });
    if (stopBtn) stopBtn.addEventListener('click', stopTts);
    if (prevBtn) prevBtn.addEventListener('click', function () {
      curIdx = Math.max(0, curIdx - 1);
      singleOnly = false;
      if (state === 'playing') startOrResume(curIdx);
      else highlightReading(curIdx);
    });
    if (nextBtn) nextBtn.addEventListener('click', function () {
      curIdx = Math.min(Math.max(0, lines.length - 1), curIdx + 1);
      singleOnly = false;
      if (state === 'playing') startOrResume(curIdx);
      else highlightReading(curIdx);
    });
    if (followBtn) followBtn.addEventListener('click', function () {
      followMode = !followMode;
      followBtn.classList.toggle('is-on', followMode);
      followBtn.setAttribute('aria-pressed', String(followMode));
      toast(followMode ? '已开启跟读模式：每句后留白供你跟读' : '已关闭跟读模式');
    });
    if (loopBtn) loopBtn.addEventListener('click', function () {
      loopLine = !loopLine;
      loopBtn.classList.toggle('is-on', loopLine);
      loopBtn.setAttribute('aria-pressed', String(loopLine));
      toast(loopLine ? '已开启单句循环（点击停止或下一句结束）' : '已关闭单句循环');
    });

    document.querySelectorAll('[data-line-speak]').forEach(function (btn) {
      btn.addEventListener('click', function (e) {
        e.preventDefault();
        e.stopPropagation();
        var idx = parseInt(btn.getAttribute('data-line-speak'), 10) || 0;
        loopLine = false;
        if (loopBtn) loopBtn.classList.remove('is-on');
        singleOnly = true;
        curIdx = idx;
        if (!hasTts) { toast('当前浏览器不支持语音朗读'); return; }
        hardStopAudio();
        state = 'playing';
        if (playBtn) playBtn.textContent = '暂停';
        speakCurrent();
      });
    });

    if (readBtn) readBtn.addEventListener('click', function () {
      if (ttsBar) ttsBar.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      if (state === 'playing') pauseTts();
      else { singleOnly = false; startOrResume(state === 'idle' ? 0 : curIdx); }
    });
    if (ttsBar && !hasTts) setStatus('当前浏览器不支持语音朗读，可切换 Chrome / Edge 使用');
  }

  /* ---------- 练习答题：答题卡计数联动 ---------- */
  function initExam() {
    var form = document.getElementById('examForm');
    if (!form) return;
    var questions = Array.prototype.slice.call(form.querySelectorAll('.question'));
    var counter = document.getElementById('answeredCount');
    var btn = document.getElementById('submitPaper');
    var submitted = form.getAttribute('data-submitted') === 'true';

    function answeredCount() {
      var n = 0;
      questions.forEach(function (q) {
        var radios = q.querySelectorAll('input[type=radio]');
        if (radios.length) {
          var checked = Array.prototype.some.call(radios, function (r) { return r.checked; });
          if (checked) n++;
        } else {
          var input = q.querySelector('input[type=text], textarea');
          if (input && input.value.trim()) n++;
        }
      });
      return n;
    }

    function update() {
      if (submitted) {
        if (counter) counter.textContent = String(questions.length);
        if (btn) { btn.disabled = true; btn.textContent = '已交卷'; }
        return;
      }
      var n = answeredCount();
      var left = questions.length - n;
      if (counter) counter.textContent = String(n);
      if (btn) {
        btn.disabled = left > 0;
        btn.textContent = left > 0 ? ('还有 ' + left + ' 题未答') : '交卷';
      }
    }

    form.addEventListener('change', update);
    form.addEventListener('input', update);
    update();

    // 交卷用时统计与双击防重（服务端另有一次性 formToken 与唯一索引兜底）
    var startAt = Date.now();
    var costInput = document.getElementById('costSeconds');
    if (costInput && !submitted) {
      setInterval(function () {
        costInput.value = String(Math.min(86400, Math.floor((Date.now() - startAt) / 1000)));
      }, 1000);
    }
    form.addEventListener('submit', function (e) {
      var currentLeft = questions.length - answeredCount();
      if (!submitted && currentLeft > 0) {
        e.preventDefault();
        toast('还有 ' + currentLeft + ' 题未答，答完再交卷');
        return;
      }
      if (form.getAttribute('data-submitting') === '1') {
        e.preventDefault();
        return;
      }
      form.setAttribute('data-submitting', '1');
      if (btn) btn.disabled = true;
    });
  }

  /* ---------- 我的学习：标签切换（支持 URL hash 直达面板） ---------- */
  function initMine() {
    var tabs = Array.prototype.slice.call(document.querySelectorAll('.mine-tab'));
    if (!tabs.length) return;
    function selectTab(key) {
      tabs.forEach(function (t) {
        var on = t.getAttribute('data-panel') === key;
        t.classList.toggle('is-active', on);
        t.setAttribute('aria-selected', String(on));
      });
      document.querySelectorAll('.mine-panel').forEach(function (p) {
        p.classList.toggle('is-active', p.id === 'panel-' + key);
      });
    }
    tabs.forEach(function (tab) {
      tab.addEventListener('click', function () { selectTab(tab.getAttribute('data-panel')); });
    });
    var hash = (location.hash || '').replace('#', '');
    if (hash && document.getElementById('panel-' + hash)) selectTab(hash);
  }

  /* ---------- 全局：护眼纸色切换 ---------- */
  function initTheme() {
    var btn = document.querySelector('[data-theme-toggle]');
    var on = false;
    try { on = document.documentElement.getAttribute('data-reading-theme') === 'eye'; } catch (e) {}
    function sync() {
      if (btn) {
        btn.classList.toggle('is-on', on);
        btn.textContent = on ? '护眼·开' : '护眼';
        btn.setAttribute('aria-pressed', String(on));
      }
    }
    sync();
    if (btn) btn.addEventListener('click', function () {
      on = !on;
      if (on) document.documentElement.setAttribute('data-reading-theme', 'eye');
      else document.documentElement.removeAttribute('data-reading-theme');
      try { localStorage.setItem('gsw_reading_theme', on ? 'eye' : 'default'); } catch (e) {}
      sync();
      toast(on ? '已切换护眼绿纸色' : '已恢复默认宣纸底色');
    });
  }

  /* ---------- 全局：搜索联想（≥2 字、300ms 防抖、上下键选择、Esc 关闭） ---------- */
  function initSuggest() {
    var inputs = Array.prototype.slice.call(document.querySelectorAll('[data-suggest-input]'));
    inputs.forEach(function (input) {
      var scope = input.closest('form') ? input.closest('form').parentNode : input.parentNode;
      var dropdown = scope ? scope.querySelector('[data-suggest-list]') : null;
      if (!dropdown) {
        dropdown = document.querySelector('[data-suggest-list]');
      }
      if (!dropdown) return;
      var items = [];
      var active = -1;
      var timer = null;
      var reqSeq = 0;

      function close() {
        dropdown.hidden = true;
        items = [];
        active = -1;
        input.setAttribute('aria-expanded', 'false');
      }

      function render() {
        if (!items.length) { close(); return; }
        dropdown.innerHTML = '';
        items.forEach(function (it, idx) {
          var a = document.createElement('a');
          a.className = 'suggest-item' + (idx === active ? ' is-active' : '');
          a.href = ctx + '/detail?id=' + encodeURIComponent(it.id);
          a.setAttribute('role', 'option');
          var t = document.createElement('span');
          t.textContent = it.title;
          var au = document.createElement('span');
          au.className = 's-author';
          au.textContent = it.author;
          a.appendChild(t);
          a.appendChild(au);
          a.addEventListener('mousedown', function (e) { e.preventDefault(); });
          a.addEventListener('click', function (e) {
            e.preventDefault();
            window.location.href = a.href;
          });
          dropdown.appendChild(a);
        });
        dropdown.hidden = false;
        input.setAttribute('aria-expanded', 'true');
      }

      input.addEventListener('input', function () {
        clearTimeout(timer);
        var q = input.value.trim();
        if (q.length < 2) { close(); return; }
        timer = setTimeout(function () {
          var seq = ++reqSeq;
          fetch(ctx + '/search?method=suggest&q=' + encodeURIComponent(q), { headers: { 'Accept': 'application/json' } })
            .then(function (r) { return r.json(); })
            .then(function (data) {
              if (seq !== reqSeq || !data || !data.ok) return;
              items = data.items || [];
              active = -1;
              render();
            }).catch(function () { close(); });
        }, 300);
      });

      input.addEventListener('keydown', function (e) {
        if (dropdown.hidden || !items.length) return;
        if (e.key === 'ArrowDown') {
          e.preventDefault();
          active = (active + 1) % items.length;
          render();
        } else if (e.key === 'ArrowUp') {
          e.preventDefault();
          active = (active - 1 + items.length) % items.length;
          render();
        } else if (e.key === 'Enter' && active >= 0) {
          e.preventDefault();
          window.location.href = ctx + '/detail?id=' + encodeURIComponent(items[active].id);
        } else if (e.key === 'Escape') {
          close();
        }
      });

      input.addEventListener('blur', function () { setTimeout(close, 180); });
    });
  }

  /* ---------- 全局：收藏无刷新切换（失败或无 JS 时降级为表单提交） ---------- */
  function initAjaxFavorite() {
    document.querySelectorAll('form.js-fav-form').forEach(function (form) {
      form.addEventListener('submit', function (e) {
        e.preventDefault();
        var btn = form.querySelector('button[type=submit]');
        var label = btn ? btn.querySelector('[data-fav-label]') : null;
        var meta = document.querySelector('meta[name="csrf-token"]');
        var body = new URLSearchParams(new FormData(form));
        fetch(ctx + '/favorite', {
          method: 'POST',
          headers: {
            'X-Requested-With': 'XMLHttpRequest',
            'Accept': 'application/json',
            'X-CSRF-Token': meta ? meta.content : ''
          },
          body: body.toString()
        }).then(function (r) { return r.json(); }).then(function (data) {
          if (data && data.ok) {
            if (btn) btn.classList.toggle('is-fav', !!data.fav);
            if (label) label.textContent = data.fav ? '已收藏' : '加入收藏';
            toast(data.message || (data.fav ? '已加入收藏' : '已取消收藏'));
          } else {
            toast((data && data.message) || '收藏操作失败');
          }
        }).catch(function () {
          form.submit();
        });
      });
    });
  }

  document.addEventListener('DOMContentLoaded', function () {
    initDetail();
    initExam();
    initMine();
    initTheme();
    initSuggest();
    initAjaxFavorite();
  });
})();
