/* 注册前端校验行为测试（Node 无依赖）：在最小 DOM 上真实执行 WebContent/static/js/app.js */
const fs = require('fs');
const path = require('path');
const vm = require('vm');

let passed = 0;
function ok(cond, name) {
  if (!cond) throw new Error('FAIL: ' + name);
  passed++;
  console.log('PASS', passed, name);
}

function classListOf(el) {
  const set = new Set((el.className || '').split(/\s+/).filter(Boolean));
  return {
    add: (c) => set.add(c),
    remove: (c) => set.delete(c),
    contains: (c) => set.has(c),
    toggle: (c, force) => {
      const on = force === undefined ? !set.has(c) : !!force;
      if (on) set.add(c); else set.delete(c);
      return on;
    },
    sync: () => { el.className = Array.from(set).join(' '); }
  };
}

function makeEl(tag, attrs = {}) {
  const el = {
    tagName: tag.toUpperCase(),
    id: attrs.id || '',
    name: attrs.name || '',
    type: attrs.type || '',
    value: attrs.value !== undefined ? attrs.value : '',
    checked: !!attrs.checked,
    files: attrs.files || [],
    className: attrs.className || '',
    textContent: '',
    children: [],
    parentNode: null,
    attributes: Object.assign({}, attrs),
    listeners: {},
    getAttribute(k) { return this.attributes[k] === undefined ? null : String(this.attributes[k]); },
    setAttribute(k, v) { this.attributes[k] = String(v); },
    addEventListener(evt, fn) { (this.listeners[evt] = this.listeners[evt] || []).push(fn); },
    dispatch(evt) {
      const e = { preventDefault() { e.defaultPrevented = true; }, defaultPrevented: false, target: this };
      (this.listeners[evt] || []).forEach((fn) => fn(e));
      return e;
    },
    focus() { this.focused = true; },
    appendChild(child) { child.parentNode = this; this.children.push(child); return child; },
    closest(sel) {
      let cur = this;
      const cls = sel.replace(/^\./, '');
      while (cur) {
        if ((cur.className || '').split(/\s+/).includes(cls)) return cur;
        cur = cur.parentNode;
      }
      return null;
    },
    querySelector(sel) {
      if (sel === '.field-error') return this.children.find((c) => (c.className || '').split(/\s+/).includes('field-error')) || null;
      return null;
    },
    querySelectorAll(sel) {
      if (sel.indexOf('input[type=radio][name="stage"]') === 0) {
        const all = collectBy(this, 'stageRadios');
        return sel.endsWith(':checked') ? all.filter((r) => r.checked) : all;
      }
      return [];
    }
  };
  el.classList = classListOf(el);
  return el;
}

const stageRadios = [];
function collectBy(root, key) {
  const out = [];
  (function walk(n) {
    if (key === 'stageRadios' && n.type === 'radio' && n.name === 'stage') out.push(n);
    (n.children || []).forEach(walk);
  })(root);
  return out;
}

const form = makeEl('form', { id: 'registerForm' });
const byId = {};
function addField(id, inputAttrs, extra = {}) {
  const field = makeEl('div', { className: 'field' + (extra.fieldClass ? ' ' + extra.fieldClass : '') });
  const el = makeEl(inputAttrs.tag || 'input', Object.assign({ id, name: id }, inputAttrs));
  field.appendChild(el);
  form.appendChild(field);
  byId[id] = el;
  return el;
}

addField('regUser', { type: 'text', value: '' });
addField('regPass', { type: 'password', value: '' });
addField('regPass2', { type: 'password', value: '' });
addField('regNick', { type: 'text', value: '' });
addField('stage', { tag: 'div', className: 'radio-row' }, { fieldClass: 'stage-group' });
const stageContainer = byId.stage;
['小学', '初中', '高中', '成人'].forEach((v, i) => {
  const r = makeEl('input', { type: 'radio', name: 'stage', value: v, checked: i === 1 });
  stageContainer.appendChild(r);
  stageRadios.push(r);
});
addField('regEdition', { tag: 'select', value: '部编版' });
addField('regEmail', { type: 'email', value: '' });
addField('regGoal', { tag: 'textarea', value: '' });
addField('regAvatar', { type: 'file', files: [] });
addField('agree', { type: 'checkbox', checked: false }, { fieldClass: 'agree-group' });

const document = {
  body: makeEl('body', { 'data-ctx': '' }),
  documentElement: makeEl('html'),
  getElementById(id) { return id === 'registerForm' ? form : (byId[id] || null); },
  createElement(tag) { return makeEl(tag); },
  querySelector(sel) {
    if (sel === 'meta[name="csrf-token"]' || sel === '[data-theme-toggle]') return null;
    return null;
  },
  querySelectorAll() { return []; },
  addEventListener(evt, fn) { if (evt === 'DOMContentLoaded') document._ready = fn; }
};

const source = fs.readFileSync(path.join(__dirname, '..', 'WebContent', 'static', 'js', 'app.js'), 'utf8');
vm.runInNewContext(source, { document, window: {}, URLSearchParams, setTimeout, clearTimeout, console }, { filename: 'app.js' });
ok(typeof document._ready === 'function', 'app.js 注册 DOMContentLoaded 初始化回调');
document._ready();
ok((form.listeners.submit || []).length === 1, '注册表单绑定 submit 就地校验监听器');

function visibleErrors() {
  return Object.values(byId).map((el) => {
    const field = el.closest('.field');
    const box = field ? field.querySelector('.field-error') : null;
    return box && box.classList.contains('is-visible') ? box.textContent : '';
  }).filter(Boolean);
}
function submit() { return form.dispatch('submit').defaultPrevented; }

// 1. 空表单：阻止提交并就地提示
ok(submit() === true, '空表单提交被前端拦截（preventDefault）');
let errs = visibleErrors();
ok(errs.some((m) => m.includes('用户名需为 4–20 位')), '用户名错误就地提示');
ok(errs.some((m) => m.includes('密码需为 8–64 位')), '密码错误就地提示');
ok(errs.some((m) => m.includes('两次输入的密码不一致')), '确认密码错误就地提示');
ok(errs.some((m) => m.includes('请先勾选并同意')), '协议未勾选就地提示');

// 2. 失焦就地校验 + 修正后消失
byId.regUser.value = 'ab';
byId.regUser.dispatch('blur');
ok(visibleErrors().some((m) => m.includes('用户名需为 4–20 位')), '失焦触发用户名就地错误');
byId.regUser.value = 'student_ok';
byId.regUser.dispatch('input');
ok(!visibleErrors().some((m) => m.includes('用户名需为 4–20 位')), '修正用户名后错误就地消失');

// 3. 弱密码、两次不一致、非法邮箱、超长目标、非法头像类型与超大头像
byId.regPass.value = '12345678';
byId.regPass2.value = '12345678';
byId.regEmail.value = 'bad@@mail';
byId.regGoal.value = '字'.repeat(301);
byId.regAvatar.files = [{ name: 'bad.exe', type: 'application/octet-stream', size: 100 }];
byId.agree.checked = true;
ok(submit() === true, '多项非法输入被前端拦截');
errs = visibleErrors();
ok(errs.some((m) => m.includes('密码需为 8–64 位')), '纯数字弱口令被前端拒绝（与服务端规则一致）');
ok(errs.some((m) => m.includes('邮箱格式不正确')), '非法邮箱被前端拒绝');
ok(errs.some((m) => m.includes('学习目标长度不能超过 300 字')), '超长学习目标被前端拒绝');
ok(errs.some((m) => m.includes('头像仅支持 JPG/PNG/WEBP/GIF')), '非法头像类型被前端拒绝');

byId.regPass.value = 'Passw0rd1';
byId.regPass2.value = 'Different1';
byId.regAvatar.files = [{ name: 'big.png', type: 'image/png', size: 6 * 1024 * 1024 }];
ok(submit() === true, '两次密码不一致与超大头像被前端拦截');
ok(visibleErrors().some((m) => m.includes('两次输入的密码不一致')), '两次密码不一致提示正确');
ok(visibleErrors().some((m) => m.includes('不超过 5MB')), '超过 5MB 头像被前端拒绝');

// 4. 合法七类组件：不阻止提交
byId.regPass2.value = 'Passw0rd1';
byId.regEmail.value = 'student@example.com';
byId.regGoal.value = '每天朗读一首古诗';
byId.regNick.value = '小雅';
byId.regAvatar.files = [{ name: 'me.png', type: 'image/png', size: 1024 }];
byId.agree.checked = true;
ok(submit() === false, '合法七类组件注册未被前端拦截，继续提交至服务端');
ok(visibleErrors().length === 0, '合法输入无残留就地错误提示');

console.log('ALL_REGISTER_FRONTEND_CHECKS_PASSED count=' + passed);
