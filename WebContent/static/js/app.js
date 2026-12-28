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
    if (toggle) {
      toggle.addEventListener('click', function () {
        var hidden = sheet.classList.toggle('hide-notes');
        toggle.setAttribute('aria-pressed', String(!hidden));
      });
    }

    var readBtn = document.getElementById('readAloudBtn');
    if (readBtn) {
      readBtn.addEventListener('click', function () {
        if (!('speechSynthesis' in window)) {
          toast('当前浏览器不支持朗读');
          return;
        }
        if (window.speechSynthesis.speaking) {
          window.speechSynthesis.cancel();
          toast('已停止朗读');
          return;
        }
        var titleEl = document.getElementById('detailTitle');
        var lines = items.map(function (it) {
          var t = it.querySelector('.line-text');
          return t ? t.textContent : '';
        });
        var u = new SpeechSynthesisUtterance((titleEl ? titleEl.textContent : '') + '。' + lines.join(''));
        u.lang = 'zh-CN';
        u.rate = 0.82;
        u.onend = function () { toast('朗读结束'); };
        window.speechSynthesis.speak(u);
        toast('开始朗读全文（再次点击可停止）');
      });
    }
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

  /* ---------- 我的学习：标签切换 ---------- */
  function initMine() {
    var tabs = Array.prototype.slice.call(document.querySelectorAll('.mine-tab'));
    if (!tabs.length) return;
    tabs.forEach(function (tab) {
      tab.addEventListener('click', function () {
        var panel = tab.getAttribute('data-panel');
        tabs.forEach(function (t) {
          var on = t === tab;
          t.classList.toggle('is-active', on);
          t.setAttribute('aria-selected', String(on));
        });
        document.querySelectorAll('.mine-panel').forEach(function (p) {
          p.classList.toggle('is-active', p.id === 'panel-' + panel);
        });
      });
    });
  }

  document.addEventListener('DOMContentLoaded', function () {
    initDetail();
    initExam();
    initMine();
  });
})();
