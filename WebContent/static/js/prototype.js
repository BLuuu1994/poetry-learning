/* ==========================================================================
   诗词讲堂 · UI 原型脚本
   原生 ES6，无框架；负责页面切换、筛选、逐句高亮、朗读、答题卡联动
   ========================================================================== */
(function () {
  'use strict';

  /* ------------------------------------------------------------------------
     数据（原型样例；正式版由 Servlet + Service 从 gsw_db 提供）
     ------------------------------------------------------------------------ */
  const POEMS = [
    { id: 'guanju',    title: '关雎',            author: '佚名', dynasty: '先秦', genre: '诗经',     scope: 'required', stage: '初中', theme: '爱情', line: '关关雎鸠，在河之洲。窈窕淑女，君子好逑。', course: true },
    { id: 'jianjia',   title: '蒹葭',            author: '佚名', dynasty: '先秦', genre: '诗经',     scope: 'required', stage: '初中', theme: '怀人', line: '蒹葭苍苍，白露为霜。所谓伊人，在水一方。', course: false },
    { id: 'caiwei',    title: '采薇（节选）',     author: '佚名', dynasty: '先秦', genre: '诗经',     scope: 'extend',   stage: '高中', theme: '思乡', line: '昔我往矣，杨柳依依。今我来思，雨雪霏霏。', course: true },
    { id: 'lisao',     title: '离骚（节选）',     author: '屈原', dynasty: '先秦', genre: '楚辞',     scope: 'required', stage: '高中', theme: '言志', line: '路漫漫其修远兮，吾将上下而求索。', course: true },
    { id: 'tiaotiao',  title: '迢迢牵牛星',       author: '佚名', dynasty: '汉魏', genre: '五言诗',   scope: 'extend',   stage: '高中', theme: '相思', line: '迢迢牵牛星，皎皎河汉女。纤纤擢素手，札札弄机杼。', course: true },
    { id: 'changge',   title: '长歌行',           author: '佚名', dynasty: '汉魏', genre: '乐府',     scope: 'required', stage: '小学', theme: '惜时', line: '少壮不努力，老大徒伤悲。', course: true },
    { id: 'shiwu',     title: '十五从军征',       author: '佚名', dynasty: '汉魏', genre: '乐府',     scope: 'required', stage: '初中', theme: '战争', line: '十五从军征，八十始得归。', course: false },
    { id: 'moshang',   title: '陌上桑',           author: '佚名', dynasty: '汉魏', genre: '乐府',     scope: 'extend',   stage: '初中', theme: '叙事', line: '日出东南隅，照我秦氏楼。', course: true },
    { id: 'guancang',  title: '观沧海',           author: '曹操', dynasty: '汉魏', genre: '乐府',     scope: 'required', stage: '初中', theme: '言志', line: '日月之行，若出其中；星汉灿烂，若出其里。', course: true },
    { id: 'guisui',    title: '龟虽寿',           author: '曹操', dynasty: '汉魏', genre: '乐府',     scope: 'required', stage: '初中', theme: '言志', line: '老骥伏枥，志在千里。烈士暮年，壮心不已。', course: true },
    { id: 'duange',    title: '短歌行',           author: '曹操', dynasty: '汉魏', genre: '乐府',     scope: 'extend',   stage: '高中', theme: '言志', line: '对酒当歌，人生几何。', course: false },
    { id: 'kongque',   title: '孔雀东南飞（节选）', author: '佚名', dynasty: '汉魏', genre: '乐府',     scope: 'extend',   stage: '高中', theme: '爱情', line: '孔雀东南飞，五里一徘徊。', course: true },
    { id: 'mulan',     title: '木兰辞',           author: '佚名', dynasty: '南北朝', genre: '乐府',   scope: 'required', stage: '初中', theme: '家国', line: '唧唧复唧唧，木兰当户织。', course: true },
    { id: 'chile',     title: '敕勒歌',           author: '佚名', dynasty: '南北朝', genre: '乐府',   scope: 'required', stage: '小学', theme: '风光', line: '天苍苍，野茫茫，风吹草低见牛羊。', course: true },
    { id: 'xizhou',    title: '西洲曲（节选）',   author: '佚名', dynasty: '南北朝', genre: '乐府',   scope: 'extend',   stage: '高中', theme: '相思', line: '采莲南塘秋，莲花过人头。', course: false }
  ];

  const COURSES = [
    { id: 1, title: '《木兰诗》精讲：从乐府本事到叙事结构', stage: '初中', type: '视频', duration: '18:40', teacher: '王老师', cover: '木', accent: true,  summary: '从《乐府诗集》的收录说起，拆解铺陈、排比与互文，理解木兰形象为何能穿越千年。', progress: 37 },
    { id: 2, title: '《诗经》里的草木与比兴',               stage: '高中', type: '视频', duration: '24:10', teacher: '李老师', cover: '诗', accent: false, summary: '关雎、蒹葭、采薇中的鸟兽草木，如何成为情感的起点？一节课建立读《诗经》的方法。', progress: 62 },
    { id: 3, title: '汉乐府两讲：陌上桑与孔雀东南飞',       stage: '初中', type: '音频', duration: '15:30', teacher: '周老师', cover: '乐', accent: false, summary: '听两首汉乐府如何讲故事：一个俏皮机智，一个缠绵悲怆，比较叙事诗的两种声口。', progress: 0 },
    { id: 4, title: '小学必背：长歌行与敕勒歌',             stage: '小学', type: '图文', duration: '8 分钟', teacher: '陈老师', cover: '风', accent: true,  summary: '读准字音、读懂画面，把「少壮不努力」与「风吹草低见牛羊」讲成两个小故事。', progress: 0 },
    { id: 5, title: '观沧海与龟虽寿：曹操诗里的两种气象',   stage: '初中', type: '视频', duration: '21:05', teacher: '王老师', cover: '观', accent: false, summary: '一写大海吞吐日月，一写老骥志在千里；合起来看建安风骨的两种侧面。', progress: 0 },
    { id: 6, title: '古诗十九首：文人五言诗的起点',         stage: '高中', type: '音频', duration: '19:40', teacher: '李老师', cover: '古', accent: false, summary: '从「迢迢牵牛星」读起，看东汉文人如何把日常思念写成千古共感。', progress: 0 },
    { id: 7, title: '楚辞入门：读懂《离骚》的「兮」字句',   stage: '高中', type: '图文', duration: '12 分钟', teacher: '周老师', cover: '辞', accent: true,  summary: '从楚地歌谣的节奏讲起，理解香草美人传统与「路漫漫其修远兮」的精神底色。', progress: 0 }
  ];

  /* 完整详情示例（正式版来自 PoemDetail 聚合对象） */
  const DETAILS = {
    mulan: {
      title: '木兰辞',
      author: '佚名',
      dynasty: '南北朝',
      genre: '乐府',
      scope: 'required',
      stage: '初中',
      theme: '家国',
      tags: ['课内必学', '初中', '北朝乐府', '叙事诗'],
      lines: [
        { text: '唧唧复唧唧，木兰当户织。',     note: '唧唧：叹息声（一说织机声）。复：又。当户：对着门。', trans: '叹息声一声接着一声，木兰对着门在织布。' },
        { text: '不闻机杼声，唯闻女叹息。',     note: '机杼：织布机。杼，梭子。唯：只。', trans: '听不到织布机的声音，只听见木兰的叹息。' },
        { text: '问女何所思，问女何所忆。',     note: '何所思：想什么。忆：思念。', trans: '问木兰在想什么，在思念什么。' },
        { text: '女亦无所思，女亦无所忆。',     note: '亦：也。无所思：没有想什么。', trans: '木兰说没有想什么，也没有思念什么。' },
        { text: '昨夜见军帖，可汗大点兵。',     note: '军帖：征兵文书。可汗：北方少数民族君主的称号。', trans: '昨夜看见征兵文书，可汗大规模征调兵员。' },
        { text: '军书十二卷，卷卷有爷名。',     note: '十二：表示多数，虚指。爷：父亲。', trans: '征兵名册很多卷，每一卷上都有父亲的名字。' },
        { text: '阿爷无大儿，木兰无长兄。',     note: '阿爷：父亲。长兄：哥哥。', trans: '父亲没有大儿子，木兰没有兄长。' },
        { text: '愿为市鞍马，从此替爷征。',     note: '市：买。鞍马：马鞍和马匹。', trans: '愿意为此去买鞍马，从此替父亲出征。' }
      ],
      appreciation: [
        '《木兰诗》以「唧唧复唧唧」起笔，不先写人，先写声；不先写战场，先写织机。短短四句，一个当户织布、停机叹息的少女就立在纸上了。',
        '全诗详略极有讲究：出征前的心理、归家后的装束写得细，十二年的征战只以「万里赴戎机，关山度若飞」数句带过。作者要写的不是一个将军，而是一个女儿——她的选择、她的思念，以及她回到故乡时「当窗理云鬓，对镜帖花黄」的柔软与欢喜。'
      ],
      story: [
        '《木兰诗》最早见于南朝陈代释智匠所编《古今乐录》，后收入宋代郭茂倩《乐府诗集》卷二十五，属「横吹曲辞 · 梁鼓角横吹曲」。它的具体年代与作者众说纷纭，一般认为产生于北魏时期，是北方民歌经过文人润色的作品。',
        '诗中的「可汗」称号、骑马射猎的习俗，以及「东市买骏马，西市买鞍鞯」的市集描写，都折射出北朝时期游牧与中原交融的社会风貌。花木兰的形象从歌辞中走出，历经唐、明、清的戏曲改编与近代影视演绎，成为「巾帼不让须眉」的文化符号。'
      ]
    },
    guanju: {
      title: '关雎',
      author: '佚名',
      dynasty: '先秦',
      genre: '诗经',
      scope: 'required',
      stage: '初中',
      theme: '爱情',
      tags: ['课内必学', '初中', '诗经 · 国风', '比兴'],
      lines: [
        { text: '关关雎鸠，在河之洲。',       note: '关关：鸟鸣声。雎鸠：一种水鸟。洲：水中的陆地。', trans: '雎鸠鸟关关地叫着，在河中的小洲上。' },
        { text: '窈窕淑女，君子好逑。',       note: '窈窕：幽闲美好。淑女：贤良美好的女子。逑：配偶。', trans: '美丽贤淑的女子，是君子的好配偶。' },
        { text: '参差荇菜，左右流之。',       note: '参差：长短不齐。荇菜：一种水生植物。流：求取。', trans: '长短不齐的荇菜，在船的左右两边去采摘。' },
        { text: '窈窕淑女，寤寐求之。',       note: '寤寐：醒着和睡着，指日夜。', trans: '美丽贤淑的女子，日日夜夜都在思念她。' },
        { text: '求之不得，寤寐思服。',       note: '思服：思念。服，怀。', trans: '追求不到，日日夜夜都在思念。' },
        { text: '悠哉悠哉，辗转反侧。',       note: '悠哉：思念深长的样子。辗转：翻来覆去。', trans: '思念绵绵不断，翻来覆去难以入睡。' }
      ],
      appreciation: [
        '《关雎》是《诗经》的开篇。它以「关关雎鸠，在河之洲」起兴，先画一幅水边春景，再落到「窈窕淑女，君子好逑」，由物及情，不着一字议论，却把爱慕写得端正而绵长。',
        '诗中「求之不得，寤寐思服」「悠哉悠哉，辗转反侧」把相思之苦写得极为具体：不是呼天抢地，而是夜里翻来覆去睡不着。孔子评《关雎》「乐而不淫，哀而不伤」，正是看重这份含蓄与节制。'
      ],
      story: [
        '《诗经》在先秦称《诗》，汉代被立为经典，成为「五经」之一。《毛诗序》认为《关雎》「风天下而正夫妇」，把它解释为后妃之德的颂歌；现代学者则多视其为一首民间婚恋歌。',
        '一首诗被读出两种味道，恰好说明《诗经》的文本有多重阐释空间。汉儒重教化，宋人重义理，今人重文学——读《关雎》时不妨两种眼光都保留：既看见水边那只雎鸠，也听见几千年课堂上的回声。'
      ]
    }
  };

  /* 页面状态 */
  const state = {
    page: 'home',
    detailId: 'mulan',
    detailActiveLine: -1,
    detailLearned: {},
    fav: false,
    library: { scope: 'all', q: '', dynasty: '', genre: '', stage: '' },
    courseStage: 'all'
  };

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));

  /* ------------------------------------------------------------------------
     工具
     ------------------------------------------------------------------------ */
  let toastTimer = null;
  function toast(msg, accent) {
    const el = $('#toast');
    el.textContent = msg;
    el.classList.toggle('is-accent', !!accent);
    el.classList.add('is-show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('is-show'), 2400);
  }

  function esc(s) {
    return String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function poemById(id) {
    return POEMS.find(p => p.id === id);
  }

  function scopeLabel(scope) {
    return scope === 'required' ? '课内必学' : '课外拓展';
  }

  const ARROW_SVG = '<svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>';

  /* ------------------------------------------------------------------------
     页面路由
     ------------------------------------------------------------------------ */
  const PAGE_VIEWS = {
    home: 'view-home',
    library: 'view-library',
    required: 'view-library',
    extend: 'view-library',
    detail: 'view-detail',
    course: 'view-course',
    teacher: 'view-teacher',
    exam: 'view-exam',
    mine: 'view-mine',
    auth: 'view-auth'
  };

  const PAGE_TITLES = {
    home: '诗词讲堂 · 古诗文讲解学习',
    library: '诗文库 · 诗词讲堂',
    required: '课内必学 · 诗词讲堂',
    extend: '课外拓展 · 诗词讲堂',
    course: '课程中心 · 诗词讲堂',
    teacher: '教师工作台 · 诗词讲堂',
    exam: '练习 · 诗词讲堂',
    mine: '我的学习 · 诗词讲堂',
    auth: '登录 / 注册 · 诗词讲堂'
  };

  function parseHash() {
    const h = (location.hash || '#home').replace(/^#/, '');
    const [page, param] = h.split('/');
    return { page: PAGE_VIEWS[page] ? page : 'home', param: param || '' };
  }

  function updateNav(page) {
    let key = page;
    if (page === 'detail') {
      const d = state.currentDetail;
      key = d && d.scope === 'required' ? 'required' : 'extend';
    }
    $$('.main-nav a').forEach(a => {
      const on = a.dataset.nav === key;
      a.classList.toggle('is-active', on);
      if (on) a.setAttribute('aria-current', 'page');
      else a.removeAttribute('aria-current');
    });
  }

  function showPage(page) {
    state.page = page;
    Object.values(PAGE_VIEWS).forEach(id => $('#' + id).classList.remove('is-active'));
    const view = $('#' + PAGE_VIEWS[page]);

    // 重新触发入场动画
    void view.offsetWidth;
    view.classList.add('is-active');

    updateNav(page);
    if (PAGE_TITLES[page]) document.title = PAGE_TITLES[page];
    window.scrollTo({ top: 0, behavior: 'auto' });
  }

  function go(page, param) {
    const hash = param ? `#${page}/${param}` : `#${page}`;
    if (location.hash === hash) {
      handleRoute();
    } else {
      location.hash = hash;
    }
  }

  function handleRoute() {
    const { page, param } = parseHash();
    if (page === 'detail') {
      renderDetail(param || state.detailId);
    }
    if (LIBRARY_PAGES[page]) {
      applyLibraryPage(page);
      renderLibrary();
    }
    if (page === 'course') renderCourses();
    showPage(page);
  }

  /* ------------------------------------------------------------------------
     首页渲染
     ------------------------------------------------------------------------ */
  function poemRowHtml(p, opts = {}) {
    const mark = p.scope === 'required'
      ? '<span class="scope-mark" aria-hidden="true">课</span>'
      : '<span class="scope-mark extend" aria-hidden="true">拓</span>';
    const arrowLabel = opts.arrow || '精读';
    return `<div class="poem-row" data-poem="${p.id}" role="link" tabindex="0" aria-label="${esc(p.title)}，${esc(p.author)}，${esc(p.dynasty)}">
      ${mark}
      <div class="row-body">
        <div class="row-title">
          <strong>${esc(p.title)}</strong>
          <span class="meta">${esc(p.author)} · ${esc(p.dynasty)} · ${esc(p.genre)}</span>
        </div>
        <div class="row-line">${esc(p.line)}</div>
      </div>
      <span class="row-arrow">${arrowLabel} ${ARROW_SVG}</span>
    </div>`;
  }

  /* ------------------------------------------------------------------------
     诗文库 / 课内必学 / 课外拓展：同一模板，不同入口
     ------------------------------------------------------------------------ */
  const LIBRARY_PAGES = {
    library: {
      scope: 'all',
      crumb: '诗文库',
      title: '诗文库',
      sub: '唐以前的古诗词，课内必学与课外拓展并置。按朝代、体裁、学段筛选，或直接搜名句。',
      label: '全部篇目'
    },
    required: {
      scope: 'required',
      crumb: '课内必学',
      title: '课内必学',
      sub: '新课标与部编版教材篇目，按小学、初中、高中同步整理，课堂上要考的都在这里。',
      label: '课内必学'
    },
    extend: {
      scope: 'extend',
      crumb: '课外拓展',
      title: '课外拓展',
      sub: '唐以前的古诗长河：诗经、楚辞、汉乐府、南北朝民歌与文人五言，按兴趣自由漫游。',
      label: '课外拓展'
    }
  };

  function applyLibraryPage(page) {
    const cfg = LIBRARY_PAGES[page];
    if (!cfg) return;
    state.library.scope = cfg.scope;
    $('#libraryCrumb').textContent = cfg.crumb;
    $('#libraryTitle').textContent = cfg.title;
    $('#librarySub').textContent = cfg.sub;
    $('#librarySectionLabel').textContent = cfg.label;
  }

  const FILTER_FIELDS = ['dynasty', 'genre', 'stage'];
  const FILTER_OPTIONS = {
    dynasty: ['先秦', '汉魏', '南北朝'],
    genre: ['诗经', '楚辞', '乐府', '五言诗'],
    stage: ['小学', '初中', '高中']
  };

  function poemMatches(p, skipField) {
    const f = state.library;
    if (skipField !== 'scope' && f.scope !== 'all' && p.scope !== f.scope) return false;
    if (skipField !== 'dynasty' && f.dynasty && p.dynasty !== f.dynasty) return false;
    if (skipField !== 'genre' && f.genre && p.genre !== f.genre) return false;
    if (skipField !== 'stage' && f.stage && p.stage !== f.stage) return false;
    if (skipField !== 'q' && f.q) {
      const q = f.q.trim().toLowerCase();
      const hay = `${p.title} ${p.author} ${p.dynasty} ${p.genre} ${p.theme} ${p.line}`.toLowerCase();
      if (q && !hay.includes(q)) return false;
    }
    return true;
  }

  function countFor(field, value) {
    return POEMS.filter(p => {
      if (field === 'scope') {
        if (p.scope !== value) return false;
        return poemMatches(p, 'scope');
      }
      if (p[field] !== value) return false;
      return poemMatches(p, field);
    }).length;
  }

  function renderFilterOptions() {
    FILTER_FIELDS.forEach(field => {
      const wrap = document.querySelector(`[data-filter-group="${field}"]`);
      if (!wrap) return;
      wrap.innerHTML = FILTER_OPTIONS[field].map(val => {
        const active = state.library[field] === val;
        const n = countFor(field, val);
        return `<button type="button" class="filter-opt ${active ? 'is-active' : ''}" data-filter="${field}" data-value="${esc(val)}" ${(!active && n === 0) ? 'disabled' : ''}>
          <span>${esc(val)}</span><span class="n">${n}</span>
        </button>`;
      }).join('');
    });
  }

  function renderActiveFilters() {
    const f = state.library;
    const chips = [];
    if (f.dynasty) chips.push({ field: 'dynasty', label: f.dynasty });
    if (f.genre) chips.push({ field: 'genre', label: f.genre });
    if (f.stage) chips.push({ field: 'stage', label: f.stage });
    if (f.q) chips.push({ field: 'q', label: `「${f.q}」` });
    $('#activeFilters').innerHTML = chips.map(c =>
      `<span class="filter-chip">${esc(c.label)}<button type="button" data-chip="${c.field}" aria-label="移除 ${esc(c.label)} 筛选">×</button></span>`
    ).join('');
  }

  function renderLibrary() {
    renderFilterOptions();
    renderActiveFilters();
    const list = POEMS.filter(p => poemMatches(p));
    $('#resultCount').textContent = `共 ${list.length} 篇`;
    $('#libraryRows').innerHTML = list.map(p => poemRowHtml(p)).join('');
    $('#libraryEmpty').hidden = list.length !== 0;
    $('#libraryRows').hidden = list.length === 0;
    $('#librarySearch').value = state.library.q;
  }

  function resetLibraryFilters() {
    const scope = state.library.scope;
    state.library = { scope, q: '', dynasty: '', genre: '', stage: '' };
    renderLibrary();
  }

  /* ------------------------------------------------------------------------
     诗文详情
     ------------------------------------------------------------------------ */
  function fallbackDetail(p) {
    const segs = p.line.split('。').filter(Boolean).map(s => s + '。');
    const lines = (segs.length ? segs : [p.line]).map((seg, i) => ({
      text: seg,
      note: i === 0 ? '该句关键字词注释正在整理中。' : '逐句注释正在整理中。',
      trans: '白话译文正在整理中。'
    }));
    return {
      title: p.title, author: p.author, dynasty: p.dynasty, genre: p.genre,
      scope: p.scope, stage: p.stage, theme: p.theme,
      tags: [scopeLabel(p.scope), p.stage, p.genre, p.theme],
      lines,
      appreciation: ['此篇的完整逐句讲解与历史故事正在整理中。原型以《木兰辞》《关雎》为完整示例，正式版将逐篇补齐注释、译文与赏析。'],
      story: null
    };
  }

  function renderDetail(id) {
    const p = poemById(id) || poemById('mulan');
    state.detailId = p.id;
    state.detailActiveLine = -1;
    const d = DETAILS[p.id] || fallbackDetail(p);

    state.currentDetail = d;

    $('#crumbTitle').textContent = d.title;
    $('#crumbSection').textContent = scopeLabel(d.scope);
    $('#crumbSection').dataset.nav = d.scope === 'required' ? 'required' : 'extend';
    $('#crumbSection').setAttribute('href', d.scope === 'required' ? '#required' : '#extend');
    $('#detailTitle').textContent = d.title;
    document.title = d.title + ' · 诗词讲堂';
    $('#detailMeta').innerHTML = `
      <a href="#library" data-nav="library">${esc(d.author)}</a>
      <span class="meta-dot">·</span><span>${esc(d.dynasty)}</span>
      <span class="meta-dot">·</span><span>${esc(d.genre)}</span>
      <span class="meta-dot">·</span><span>${esc(d.stage)}</span>`;

    $('#detailTags').innerHTML = (d.tags || []).map((t, i) => {
      const cls = i === 0 ? (d.scope === 'required' ? 'tag tag-accent' : 'tag tag-teal') : 'tag';
      return `<span class="${cls}">${esc(t)}</span>`;
    }).join('');

    const scopeTag = $('#asideScopeTag');
    scopeTag.textContent = scopeLabel(d.scope);
    scopeTag.className = 'tag ' + (d.scope === 'required' ? 'tag-accent' : 'tag-teal');

    $('#lineList').innerHTML = d.lines.map((l, i) => `
      <li class="line-item" data-index="${i}" tabindex="0" role="button" aria-label="第 ${i + 1} 句：${esc(l.text)}">
        <span class="line-text">${esc(l.text)}</span>
        <span class="line-side">
          <span class="line-note"><b>注</b>${esc(l.note)}</span>
          <span class="line-trans"><b>译</b>${esc(l.trans)}</span>
        </span>
      </li>`).join('');

    $('#detailAppreciation').innerHTML = (d.appreciation || []).map(t => `<p>${esc(t)}</p>`).join('');

    const storyBlock = $('#storyBlock');
    if (d.story && d.story.length) {
      storyBlock.hidden = false;
      $('#detailStory').innerHTML = d.story.map(t => `<p>${esc(t)}</p>`).join('');
    } else {
      storyBlock.hidden = true;
    }

    // 进度：已学句数
    state.detailLearned[p.id] = 0;
    updateDetailProgress();

    // 收藏状态按篇目重置
    state.fav = false;
    $('#favBtn').classList.remove('is-fav');
    $('#favText').textContent = '加入收藏';

    // 注释默认打开
    $('#poemSheet').classList.remove('hide-notes');
    const tn = $('#toggleNote');
    tn.setAttribute('aria-pressed', 'true');

    // 相关阅读
    const related = POEMS.filter(x => x.id !== p.id)
      .sort((a, b) => (a.dynasty === p.dynasty ? -1 : 0) - (b.dynasty === p.dynasty ? -1 : 0))
      .slice(0, 3);
    $('#relatedRows').innerHTML = related.map(x => poemRowHtml(x)).join('');
  }

  function updateDetailProgress() {
    const d = state.currentDetail;
    const total = d ? d.lines.length : 1;
    const learned = state.detailLearned[state.detailId] || 0;
    const pct = Math.min(100, Math.round((learned / total) * 100));
    $('#detailProgressFill').style.width = pct + '%';
    $('#detailProgressText').textContent = `${learned} / ${total} 句`;
  }

  function activateLine(index) {
    const items = $$('#lineList .line-item');
    items.forEach((el, i) => el.classList.toggle('is-active', i === index));
    state.detailActiveLine = index;
    state.detailLearned[state.detailId] = (state.detailLearned[state.detailId] || 0) + 1;
    updateDetailProgress();
  }

  /* ------------------------------------------------------------------------
     课程中心
     ------------------------------------------------------------------------ */
  function renderCourses() {
    $$('.stage-tab').forEach(tab => {
      const active = tab.dataset.stage === state.courseStage;
      tab.classList.toggle('is-active', active);
      tab.setAttribute('aria-selected', String(active));
    });
    const list = COURSES.filter(c => state.courseStage === 'all' || c.stage === state.courseStage);
    $('#courseList').innerHTML = list.map(c => `
      <article class="course-item">
        <div class="course-cover ${c.accent ? 'accent' : ''}" aria-hidden="true">${c.cover}</div>
        <div class="ci-body">
          <h3>${esc(c.title)}</h3>
          <div class="ci-meta">
            <span>${esc(c.teacher)}</span><span>${esc(c.stage)}</span><span>${esc(c.type)}</span><span>${esc(c.duration)}</span>
          </div>
          <p class="ci-summary">${esc(c.summary)}</p>
        </div>
        <div class="ci-side">
          <span class="ci-type">${esc(c.type)}</span>
          <button class="btn btn-ghost" type="button" data-toast="课程播放页在正式版提供（原型演示）">${c.progress > 0 ? '继续学习' : '开始学习'}</button>
        </div>
      </article>`).join('');
  }

  /* ------------------------------------------------------------------------
     练习答题：答题卡计数联动
     ------------------------------------------------------------------------ */
  function examQuestions() {
    return $$('#examForm .question');
  }

  function questionAnswered(q) {
    const radios = $$('input[type=radio]', q);
    if (radios.length) return radios.some(r => r.checked);
    const input = $('input[type=text], textarea', q);
    return !!(input && input.value.trim());
  }

  function updateExamBar() {
    if (!$('#examForm')) return;
    const qs = examQuestions();
    const answered = qs.filter(questionAnswered).length;
    const left = qs.length - answered;
    $('#answeredCount').textContent = answered;
    const btn = $('#submitPaper');
    btn.disabled = left > 0 || state.examSubmitted;
    if (state.examSubmitted) {
      btn.textContent = '已交卷';
    } else {
      btn.textContent = left > 0 ? `还有 ${left} 题未答` : '交卷';
    }
  }

  function submitExam(e) {
    e.preventDefault();
    if (state.examSubmitted) return;
    const qs = examQuestions();
    let objectiveCorrect = 0;
    let rightCount = 0;

    qs.forEach(q => {
      q.classList.add('reviewed');
      const answer = q.dataset.answer;
      const qNo = q.dataset.q;

      if (qNo === '5') {
        const ta = $('textarea', q);
        const verdict = document.createElement('span');
        verdict.className = 'q-verdict';
        verdict.textContent = '已提交 · 待批阅';
        $('.q-head', q).appendChild(verdict);
        ta.disabled = true;
        return;
      }

      if (qNo === '4') {
        const input = $('input[type=text]', q);
        const normalized = input.value.replace(/[\s，。,.!！?？]/g, '');
        const right = normalized === answer;
        if (right) { objectiveCorrect += 20; rightCount++; }
        input.disabled = true;
        const verdict = document.createElement('span');
        verdict.className = 'q-verdict ' + (right ? 'right' : 'wrong');
        verdict.textContent = right ? '正确' : `错误 · 答案：${answer}`;
        $('.q-head', q).appendChild(verdict);
        return;
      }

      const checked = $('input[type=radio]:checked', q);
      const right = !!checked && checked.value === answer;
      if (right) { objectiveCorrect += 20; rightCount++; }
      $$('input[type=radio]', q).forEach(r => {
        r.disabled = true;
        const opt = r.closest('.option');
        if (r.value === answer) opt.classList.add('is-right');
        if (r.checked && !right) opt.classList.add('is-wrong');
      });
      const verdict = document.createElement('span');
      verdict.className = 'q-verdict ' + (right ? 'right' : 'wrong');
      verdict.textContent = right ? '正确' : `错误 · 正确答案：${answer}`;
      $('.q-head', q).appendChild(verdict);
    });

    state.examSubmitted = true;
    $('#scoreNum').textContent = objectiveCorrect;
    $('#examSummary').textContent = `客观题答对 ${rightCount} / 4 题，得 ${objectiveCorrect} / 80 分；简答题由教师批阅后计入总分。`;
    $('#examResult').hidden = false;
    updateExamBar();
    $('#examResult').scrollIntoView({ behavior: 'smooth', block: 'center' });
    toast(`已交卷，客观题 ${objectiveCorrect} 分`, true);
  }

  /* ------------------------------------------------------------------------
     事件绑定
     ------------------------------------------------------------------------ */
  function bindEvents() {
    // 页面链接
    document.addEventListener('click', e => {
      const nav = e.target.closest('[data-nav]');
      if (nav) {
        e.preventDefault();
        go(nav.dataset.nav);
        return;
      }

      const poemEl = e.target.closest('[data-poem]');
      if (poemEl) {
        e.preventDefault();
        go('detail', poemEl.dataset.poem);
        return;
      }

      const kw = e.target.closest('[data-kw]');
      if (kw) {
        state.library = { scope: 'all', q: kw.dataset.kw, dynasty: '', genre: '', stage: '' };
        go('library');
        return;
      }

      const toastEl = e.target.closest('[data-toast]');
      if (toastEl) {
        e.preventDefault();
        toast(toastEl.dataset.toast);
        return;
      }

      // 筛选选项
      const fOpt = e.target.closest('[data-filter]');
      if (fOpt) {
        const field = fOpt.dataset.filter;
        const value = fOpt.dataset.value;
        state.library[field] = state.library[field] === value ? '' : value;
        renderLibrary();
        return;
      }

      // 移除已选标签
      const chip = e.target.closest('[data-chip]');
      if (chip) {
        const field = chip.dataset.chip;
        if (field === 'q') state.library.q = '';
        else if (field === 'scope') state.library.scope = 'all';
        else state.library[field] = '';
        renderLibrary();
        return;
      }

      // 学段标签
      const stageTab = e.target.closest('.stage-tab');
      if (stageTab) {
        state.courseStage = stageTab.dataset.stage;
        renderCourses();
        return;
      }

      // 我的学习 tab
      const mineTab = e.target.closest('.mine-tab');
      if (mineTab) {
        $$('.mine-tab').forEach(t => {
          const on = t === mineTab;
          t.classList.toggle('is-active', on);
          t.setAttribute('aria-selected', String(on));
        });
        $$('.mine-panel').forEach(p => p.classList.toggle('is-active', p.id === 'panel-' + mineTab.dataset.panel));
        return;
      }

      // 登录 / 注册切换
      const authTab = e.target.closest('[data-auth]');
      if (authTab) {
        switchAuth(authTab.dataset.auth);
        return;
      }
      const authJump = e.target.closest('[data-auth-jump]');
      if (authJump) {
        switchAuth(authJump.dataset.authJump);
        return;
      }
    });

    // 键盘可达：篇目行 / 诗句行
    document.addEventListener('keydown', e => {
      if (e.key !== 'Enter' && e.key !== ' ') return;
      const row = e.target.closest('.poem-row, .line-item');
      if (row) {
        e.preventDefault();
        row.click();
      }
    });

    // 首页搜索
    $('#homeSearch').addEventListener('submit', e => {
      e.preventDefault();
      const q = $('#homeSearchInput').value.trim();
      state.library = { scope: 'all', q, dynasty: '', genre: '', stage: '' };
      go('library');
    });

    // 诗文库内搜索
    $('#librarySearch').addEventListener('input', e => {
      state.library.q = e.target.value;
      renderLibrary();
      // 保持焦点与光标
      const input = $('#librarySearch');
      input.focus();
      const v = input.value;
      input.value = '';
      input.value = v;
    });

    $('#filterReset').addEventListener('click', resetLibraryFilters);
    $('#emptyReset').addEventListener('click', resetLibraryFilters);

    // 详情：逐句点击
    $('#lineList').addEventListener('click', e => {
      const item = e.target.closest('.line-item');
      if (!item) return;
      activateLine(Number(item.dataset.index));
    });

    // 详情：注释开关
    $('#toggleNote').addEventListener('click', () => {
      const sheet = $('#poemSheet');
      const hidden = sheet.classList.toggle('hide-notes');
      $('#toggleNote').setAttribute('aria-pressed', String(!hidden));
      $('#sheetHintBottom').textContent = hidden ? '注释与译文已隐藏 · 点击右上角开关可恢复' : '原文与注释逐句对照 · 点击句子可高亮';
    });

    // 详情：收藏
    $('#favBtn').addEventListener('click', () => {
      state.fav = !state.fav;
      $('#favBtn').classList.toggle('is-fav', state.fav);
      $('#favText').textContent = state.fav ? '已收藏' : '加入收藏';
      toast(state.fav ? '已加入收藏' : '已取消收藏', state.fav);
    });

    // 详情：朗读全文
    $('#readAloudBtn').addEventListener('click', () => {
      const d = state.currentDetail;
      if (!d) return;
      if (!('speechSynthesis' in window)) {
        toast('当前浏览器不支持朗读，已降级为原生音频控件');
        return;
      }
      if (speechSynthesis.speaking) {
        speechSynthesis.cancel();
        toast('已停止朗读');
        return;
      }
      const text = d.title + '。' + d.lines.map(l => l.text).join('');
      const u = new SpeechSynthesisUtterance(text);
      u.lang = 'zh-CN';
      u.rate = 0.82;
      u.onend = () => toast('朗读结束');
      speechSynthesis.speak(u);
      toast('开始朗读全文（再次点击可停止）');
    });

    // 答题：计数联动
    $('#examForm').addEventListener('change', updateExamBar);
    $('#examForm').addEventListener('input', updateExamBar);
    $('#examForm').addEventListener('submit', submitExam);

    // 登录/注册表单（原型提示，不真正提交）
    $('#authLogin').addEventListener('submit', e => {
      e.preventDefault();
      toast('登录成功（原型演示）', true);
    });
    $('#authRegister').addEventListener('submit', e => {
      e.preventDefault();
      if (!$('#agree').checked) {
        toast('请先勾选同意用户协议');
        return;
      }
      toast('注册成功，已创建学生账号（原型演示）', true);
    });

    // 路由
    window.addEventListener('hashchange', handleRoute);
  }

  function switchAuth(which) {
    $$('.auth-switch button').forEach(b => {
      const on = b.dataset.auth === which;
      b.classList.toggle('is-active', on);
      b.setAttribute('aria-selected', String(on));
    });
    $('#authLogin').classList.toggle('is-active', which === 'login');
    $('#authRegister').classList.toggle('is-active', which === 'register');
  }

  /* ------------------------------------------------------------------------
     初始化
     ------------------------------------------------------------------------ */
  function init() {
    renderLibrary();
    renderCourses();
    renderDetail('mulan');
    bindEvents();

    if (!location.hash) {
      history.replaceState(null, '', '#home');
    }
    handleRoute();
    updateExamBar();
  }

  document.addEventListener('DOMContentLoaded', init);
})();
