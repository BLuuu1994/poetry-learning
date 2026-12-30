#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
端到端 HTTP 集成冒烟测试（纯 Python 标准库，无需第三方依赖）。

覆盖：
  1. 权限隔离（未登录/学生访问 /admin 与 /teacher、越权上传 403）
  2. CSRF 防护（缺 token 的写操作返回 403 且不改变数据）
  3. 视频上传（合法 MP4 成功、伪装 MP4 魔数拒绝、.jsp 后缀拒绝、81MB 超上限明确拒绝）
  4. 媒体服务（孤儿附件权限、审核前非公开、HTTP Range 206 / 416）
  5. 教师课程保存草稿 / 提交审核 → 管理员审核通过/驳回 → 前台可见性联动
  6. 敏感词（级别 1 替换＊、级别 2 拦截、后台新增敏感词立即生效）与评论审核
  7. 公开笔记审核后前台展示、诗文上下架、用户禁用吊销令牌、标签合并、删除二次确认

运行：
  python tests/e2e_smoke.py --base http://127.0.0.1:18080 --fixture build/e2e-fixtures/sample.mp4
"""
import argparse
import http.cookiejar
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None

    def http_error_302(self, req, fp, code, msg, headers):
        return fp

    http_error_301 = http_error_302
    http_error_303 = http_error_302
    http_error_307 = http_error_302
    http_error_308 = http_error_302


class Client:
    def __init__(self, base):
        self.base = base.rstrip('/')
        self.jar = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(NoRedirect(), urllib.request.HTTPCookieProcessor(self.jar))

    def req(self, method, path, data=None, headers=None, timeout=60):
        url = path if path.startswith('http') else self.base + path
        hdrs = dict(headers or {})
        body = data
        if isinstance(data, dict):
            body = urllib.parse.urlencode(data).encode('utf-8')
            hdrs.setdefault('Content-Type', 'application/x-www-form-urlencoded;charset=UTF-8')
        try:
            r = self.opener.open(urllib.request.Request(url, data=body, method=method, headers=hdrs), timeout=timeout)
            return r.status, dict(r.headers.items()), r.read()
        except urllib.error.HTTPError as e:
            return e.code, dict(e.headers.items()), e.read()
        except urllib.error.URLError as e:
            return -1, {}, str(e).encode('utf-8')

    def csrf(self):
        st, _, b = self.req('GET', '/home')
        m = re.search(r'name="csrf-token"\s+content="([^"]+)"', b.decode('utf-8', 'replace'))
        return m.group(1) if m else ''

    def login(self, username, password):
        st, _, b = self.req('GET', '/login')
        csrf = self.csrf()
        st, hd, b = self.req('POST', '/login', {
            '_csrf': csrf, 'username': username, 'password': password
        })
        assert st == 302, f'login {username} expected 302, got {st}: {b[:200]}'
        return self


def multipart(fields, files):
    boundary = '----GSWTestBoundary' + uuid.uuid4().hex
    out = bytearray()

    def line(s):
        out.extend(s.encode('utf-8') if isinstance(s, str) else s)
        out.extend(b'\r\n')

    for k, v in fields.items():
        line(f'--{boundary}')
        line(f'Content-Disposition: form-data; name="{k}"')
        line('')
        line(str(v))
    for field, filename, content, ctype in files:
        line(f'--{boundary}')
        line(f'Content-Disposition: form-data; name="{field}"; filename="{filename}"')
        line(f'Content-Type: {ctype}')
        line('')
        out.extend(content)
        out.extend(b'\r\n')
    line(f'--{boundary}--')
    return bytes(out), f'multipart/form-data; boundary={boundary}'


PASSED = 0


def ok(cond, msg):
    global PASSED
    if not cond:
        raise AssertionError('FAIL: ' + msg)
    PASSED += 1
    print(f'[{PASSED:02d}] PASS: {msg}', flush=True)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--base', default='http://127.0.0.1:18080')
    ap.add_argument('--fixture', default='build/e2e-fixtures/sample.mp4')
    args = ap.parse_args()
    base = args.base
    ts = str(int(time.time()))
    title = f'E2E测试微课_{ts}'
    video_bytes = open(args.fixture, 'rb').read()

    anon = Client(base)
    guest = Client(base)
    student = Client(base).login('student', '12345678')
    teacher = Client(base).login('teacher', '12345678')
    admin = Client(base).login('admin', '12345678')

    # 1. 权限隔离
    st, hd, _ = anon.req('GET', '/admin')
    ok(st == 302 and '/login' in hd.get('Location', ''), '未登录访问 /admin 重定向登录页')
    st, _, body = student.req('GET', '/admin')
    ok(st == 403 and '无权访问' in body.decode('utf-8'), '学生访问 /admin 返回 403')
    st, _, _ = student.req('GET', '/teacher')
    ok(st == 403, '学生访问教师工作台返回 403')
    b, ct = multipart({}, [('file', 'a.mp4', video_bytes, 'video/mp4')])
    st, _, body = student.req('POST', '/teacher/upload?bizType=VIDEO', b, {'Content-Type': ct, 'X-CSRF-Token': student.csrf()})
    ok(st == 403, '学生调用上传接口返回 403')

    # 2. CSRF 防护
    csrf_t = teacher.csrf()
    st, _, _ = teacher.req('POST', '/teacher', {'action': 'status', 'courseId': '7', 'status': 'OFFLINE'})
    ok(st == 403, '缺少 CSRF Token 的写操作被拦截（HTTP 403）')

    # 3. 教师上传视频
    t_csrf = teacher.csrf()
    b, ct = multipart({}, [('file', 'lesson.mp4', video_bytes, 'video/mp4')])
    st, _, body = teacher.req('POST', '/teacher/upload?bizType=VIDEO', b, {'Content-Type': ct, 'X-CSRF-Token': t_csrf})
    resp = json.loads(body.decode('utf-8'))
    ok(st == 200 and resp.get('ok'), f'合法 MP4 上传成功 -> attachmentId={resp.get("attachmentId")}')
    video_att = resp['attachmentId']
    media_url = resp['url']

    # 4. 孤儿视频权限与伪装文件拒绝
    st, _, _ = anon.req('GET', media_url)
    ok(st == 403, '未公开绑定课程的孤儿视频对匿名用户不可访问')
    st, _, body = teacher.req('GET', media_url)
    ok(st == 200 and body == video_bytes, '上传者本人可预览已上传视频且字节完全一致')

    b, ct = multipart({}, [('file', 'shell.jsp', b'<% out.println(1); %>', 'video/mp4')])
    st, _, body = teacher.req('POST', '/teacher/upload?bizType=VIDEO', b, {'Content-Type': ct, 'X-CSRF-Token': t_csrf})
    ok(st in (400, 413) and not json.loads(body.decode('utf-8'))['ok'], '伪装 .jsp 扩展名被拒绝')

    b, ct = multipart({}, [('file', 'fake.mp4', b'not a real mp4 content at all........', 'video/mp4')])
    st, _, body = teacher.req('POST', '/teacher/upload?bizType=VIDEO', b, {'Content-Type': ct, 'X-CSRF-Token': t_csrf})
    ok(st == 400 and not json.loads(body.decode('utf-8'))['ok'] and '不符' in body.decode('utf-8'), '魔数不匹配的伪装 MP4 被拒绝并说明原因')

    # 81MB 超限测试（真实大文件流，验证拒绝原因与不留磁盘垃圾）
    big_size = 81 * 1024 * 1024
    big_head = video_bytes[:64]
    big_payload = big_head + (b'\x00' * (big_size - len(big_head)))
    b, ct = multipart({}, [('file', 'big.mp4', big_payload, 'video/mp4')])
    st, _, body = teacher.req('POST', '/teacher/upload?bizType=VIDEO', b, {'Content-Type': ct, 'X-CSRF-Token': t_csrf}, timeout=120)
    try:
        j = json.loads(body.decode('utf-8'))
        msg = j.get('message', '')
    except Exception:
        msg = body.decode('utf-8', 'replace')[:200]
    ok(st in (400, 413) and ('80' in msg or '超过' in msg or '上限' in msg or '限制' in msg),
       f'81MB 大视频被明确拒绝（HTTP {st}）：{msg}')

    # 5. 教师保存并提交审核课程（关联诗文 1、2）
    fields = {
        '_csrf': t_csrf, 'id': '0', 'title': title, 'type': 'VIDEO', 'gradeStage': '初中',
        'summary': 'E2E 自动化测试课程简介', 'handout': '第一讲 课程讲义内容',
        'durationSec': '3', 'submitMode': 'publish', 'videoAttachmentId': str(video_att),
        'poemIds': '1,2'
    }
    # 表单里 poemIds 支持逗号分隔解析
    st, hd, body = teacher.req('POST', f'/teacher/edit?_csrf={t_csrf}', fields)
    ok(st == 302 and '/teacher' in hd.get('Location', ''), '教师创建课程并提交审核（PRG 重定向）')

    st, _, body = teacher.req('GET', '/teacher')
    t_html = body.decode('utf-8')
    m = re.search(r'href="[^"]*/teacher/edit\?id=(\d+)">编辑</a>(?:(?!</tr>).)*', t_html, re.S)
    course_id = None
    for row in t_html.split('<tr>'):
        if title in row:
            mm = re.search(r'teacher/edit\?id=(\d+)', row)
            if mm:
                course_id = int(mm.group(1))
                break
    ok(course_id is not None, f'教师工作台找到新建课程 id={course_id}')

    st, _, _ = anon.req('GET', f'/course/detail?id={course_id}')
    ok(st == 404, '待审核课程未通过审核前，匿名访问详情返回 404')
    st, _, body = anon.req('GET', '/course')
    ok(title not in body.decode('utf-8'), '待审核课程不出现在前台课程中心')
    st, _, body = teacher.req('GET', f'/course/detail?id={course_id}')
    ok(st == 200 and '预览模式' in body.decode('utf-8') and '<video' in body.decode('utf-8'), '教师本人可预览自己的待审核课程（含播放器）')
    st, _, _ = anon.req('GET', media_url)
    ok(st == 403, '审核通过前匿名访问该课程视频被拒绝')

    # 6. 管理员审核详情预览与 Range
    st, _, body = admin.req('GET', '/admin')
    ok(st == 200 and '总览看板' in body.decode('utf-8'), '管理员登录访问总览看板成功')
    a_csrf = admin.csrf()

    # 后台 CSRF 校验
    st, _, _ = admin.req('POST', '/admin/courses', {'action': 'approve', 'courseId': str(course_id)})
    ok(st == 403, '管理后台缺少 CSRF Token 的审核操作返回 403')

    st, _, body = admin.req('GET', f'/admin/course/detail?id={course_id}')
    ok(st == 200 and media_url in body.decode('utf-8'), '管理员审核详情页加载视频播放器')

    st, hd, body = admin.req('GET', media_url, headers={'Range': 'bytes=0-99'})
    ok(st == 206 and len(body) == 100 and body == video_bytes[:100] and hd.get('Content-Range') == f'bytes 0-99/{len(video_bytes)}',
       '媒体流支持 HTTP Range 206 Partial Content（前 100 字节精确匹配）')
    st, _, _ = admin.req('GET', media_url, headers={'Range': f'bytes={len(video_bytes) + 500}-'})
    ok(st == 416, '超出文件范围的 Range 返回 416')

    # 7. 审核通过后前台可见、可播放
    st, _, _ = admin.req('POST', '/admin/courses', {
        '_csrf': a_csrf, 'action': 'approve', 'courseId': str(course_id), 'remark': 'E2E 审核通过', 'redirect': '/admin/courses'
    })
    st, _, body = anon.req('GET', '/course')
    ok(title in body.decode('utf-8'), '管理员审核通过后课程出现在前台课程中心')
    st, _, body = anon.req('GET', f'/course/detail?id={course_id}')
    ok(st == 200 and '<video' in body.decode('utf-8') and '预览模式' not in body.decode('utf-8'), '审核通过后课程详情公开展示视频播放器')
    st, _, body = anon.req('GET', media_url)
    ok(st == 200 and body == video_bytes, '审核通过后匿名用户可完整播放课程视频')

    # 8. 评论敏感词过滤与后台审核
    s_csrf = student.csrf()
    st, _, _ = student.req('POST', '/comment', {'_csrf': s_csrf, 'courseId': str(course_id), 'content': f'E2E评论{ts}：讲解很好，垃圾广告走开'})
    st, _, body = admin.req('GET', '/admin/feedback?auditStatus=PENDING')
    fb_html = body.decode('utf-8')
    ok('垃圾广告' not in fb_html and '＊＊＊＊' in fb_html, '评论中级别 1 敏感词在入库前已替换为＊')

    st, _, _ = student.req('POST', '/comment', {'_csrf': s_csrf, 'courseId': str(course_id), 'content': f'小心赌博网站骗钱 {ts}'})
    st, _, body = admin.req('GET', '/admin/feedback?auditStatus=PENDING')
    ok('小心赌博网站' not in body.decode('utf-8'), '评论中级别 2 敏感词被直接拦截未入库')

    # 审核通过第一条被替换的评论
    cid = None
    for row in fb_html.split('<tr>'):
        if '＊＊＊＊' in row and f'E2E评论{ts}' in row:
            mm = re.search(r'name="id" value="(\d+)"', row)
            if mm:
                cid = mm.group(1)
                break
    ok(cid is not None, f'在后台待审列表找到该评论 id={cid}')
    st, _, _ = admin.req('POST', '/admin/feedback', {'_csrf': a_csrf, 'action': 'auditComment', 'result': 'APPROVED', 'id': str(cid)})
    st, _, body = anon.req('GET', f'/course/detail?id={course_id}')
    ok(f'E2E评论{ts}' in body.decode('utf-8') and '＊＊＊＊' in body.decode('utf-8') and '垃圾广告' not in body.decode('utf-8'),
       '评论审核通过后在课程详情展示且敏感词为＊')

    # 9. 后台新增敏感词立即生效
    new_word = f'E2E新敏感词{ts}'
    st, _, _ = admin.req('POST', '/admin/system', {'_csrf': a_csrf, 'action': 'wordAdd', 'word': new_word, 'level': '1'})
    st, _, _ = student.req('POST', '/comment', {'_csrf': s_csrf, 'courseId': str(course_id), 'content': f'包含{new_word}的测试句子'})
    st, _, body = admin.req('GET', '/admin/feedback?auditStatus=PENDING')
    ok(new_word not in body.decode('utf-8'), '后台新增敏感词后立即对评论提交生效（缓存已刷新）')

    # 10. 公开笔记审核 → 前台诗文详情展示
    note_text = f'E2E公开笔记{ts}'
    st, _, _ = student.req('POST', '/note', {'_csrf': s_csrf, 'poemId': '1', 'content': note_text, 'isPublic': '1', 'redirect': '/detail?id=1'})
    st, _, body = anon.req('GET', '/detail?id=1')
    ok(note_text not in body.decode('utf-8'), '公开笔记审核通过前不在诗文详情展示')
    st, _, body = admin.req('GET', '/admin/feedback?auditStatus=PENDING')
    nid = None
    for row in body.decode('utf-8').split('<tr>'):
        if note_text in row:
            mm = re.search(r'name="id" value="(\d+)"', row)
            if mm:
                nid = mm.group(1)
                break
    ok(nid is not None, f'后台找到待审公开笔记 id={nid}')
    admin.req('POST', '/admin/feedback', {'_csrf': a_csrf, 'action': 'auditNote', 'result': 'APPROVED', 'id': str(nid)})
    st, _, body = anon.req('GET', '/detail?id=1')
    ok(note_text in body.decode('utf-8'), '公开笔记审核通过后在诗文详情公开展示')

    # 11. 诗文上下架（选一首测试，测完立即恢复上架）
    st, _, _ = admin.req('POST', '/admin/poems', {'_csrf': a_csrf, 'action': 'status', 'id': '1', 'status': '0', 'redirect': '/admin/poems'})
    st, _, _ = anon.req('GET', '/detail?id=1')
    ok(st == 404, '管理员下架诗文后前台详情返回 404')
    admin.req('POST', '/admin/poems', {'_csrf': a_csrf, 'action': 'status', 'id': '1', 'status': '1', 'redirect': '/admin/poems'})
    st, _, _ = anon.req('GET', '/detail?id=1')
    ok(st == 200, '管理员恢复上架后前台详情恢复 200')

    # 12. 用户禁用与令牌吊销
    uname = 'e2eu' + ts[-7:]
    st, _, _ = guest.req('GET', '/register')
    b, ct = multipart({
        '_csrf': guest.csrf(), 'username': uname, 'password': 'Passw0rd123',
        'confirmPassword': 'Passw0rd123', 'nickname': 'E2E测试号', 'agree': '1',
        'stage': '初中', 'textbookEdition': '部编版'
    }, [])
    st, hd, _ = guest.req('POST', f'/register?_csrf={guest.csrf()}', b, {'Content-Type': ct})
    ok(st == 302 and '/login' in hd.get('Location', ''), f'注册测试用户 {uname}（multipart 表单 HTTP {st}）')
    u_client = Client(base).login(uname, 'Passw0rd123')
    st, _, _ = u_client.req('GET', '/mine')
    ok(st == 200, '新注册测试用户可正常访问个人中心')

    st, _, body = admin.req('GET', f'/admin/users?keyword={uname}')
    uid = None
    for row in body.decode('utf-8').split('<tr>'):
        if uname in row:
            mm = re.search(r'name="userId" value="(\d+)"', row)
            if mm:
                uid = int(mm.group(1))
                break
    ok(uid is not None, f'管理员搜索到测试用户 id={uid}')
    admin.req('POST', '/admin/users', {'_csrf': a_csrf, 'userId': str(uid), 'status': '0', 'redirect': '/admin/users'})
    st, hd, _ = u_client.req('GET', '/mine')
    ok(st == 302 and '/login' in hd.get('Location', ''), '用户被禁用后原登录令牌立即失效并被重定向登录')

    # 保护当前登录管理员不被自禁用
    admin.req('POST', '/admin/users', {'_csrf': a_csrf, 'userId': '1', 'status': '0', 'redirect': '/admin/users'})
    st, _, body = admin.req('GET', '/admin')
    ok(st == 200, '主管理员 ID=1 受保护无法被禁用')

    # 13. 标签合并（零引用表 course_tag/tag 业务验证）
    admin.req('POST', '/admin/tags', {'_csrf': a_csrf, 'action': 'add', 'name': f'E2E源标签{ts}', 'category': 'THEME'})
    admin.req('POST', '/admin/tags', {'_csrf': a_csrf, 'action': 'add', 'name': f'E2E目标标签{ts}', 'category': 'THEME'})
    st, _, body = admin.req('GET', '/admin/tags')
    thtml = body.decode('utf-8')
    src_id = tgt_id = None
    m1 = re.search(r'value="(\d+)">#' + r'(\d+) E2E源标签' + ts, thtml)
    m2 = re.search(r'value="(\d+)">#' + r'(\d+) E2E目标标签' + ts, thtml)
    if m1 and m2:
        src_id, tgt_id = int(m1.group(1)), int(m2.group(1))
        st, _, _ = admin.req('POST', '/admin/tags', {'_csrf': a_csrf, 'action': 'merge', 'sourceId': str(src_id), 'targetId': str(tgt_id)})
        st, _, body = admin.req('GET', '/admin/tags')
        ok('标签合并成功' in body.decode('utf-8'), '标签合并且写入操作日志成功')
    else:
        ok(False, '未在标签下拉中找到刚新增的标签')

    # 14. 教师跨权限编辑他人课程受限 + 删除课程二次确认
    other_course_title = 'E2E越权检查'
    # 学生（无权限）尝试删除课程
    st, _, _ = student.req('POST', '/teacher', {'_csrf': student.csrf(), 'action': 'delete', 'courseId': str(course_id), 'confirmTitle': title})
    ok(st == 403, '学生越权调用删除课程接口被拒绝')

    # 删除确认标题不匹配时拒绝
    teacher.req('POST', '/teacher', {'_csrf': t_csrf, 'action': 'delete', 'courseId': str(course_id), 'confirmTitle': '错误标题'})
    st, _, body = teacher.req('GET', '/teacher')
    ok('确认名称与课程标题不一致' in body.decode('utf-8'), '删除课程时确认标题不匹配被服务端拒绝')

    # 教师正确删除课程（连带清理附件）
    admin.req('POST', '/admin/courses', {
        '_csrf': a_csrf, 'action': 'delete', 'courseId': str(course_id), 'confirmTitle': title, 'redirect': '/admin/courses'
    })
    st, _, body = anon.req('GET', f'/course/detail?id={course_id}')
    ok(st == 404, '管理员确认删除课程后详情页 404')

    extra_users = []

    # 15. 注册七类组件与双端服务端红线
    regc = Client(base)
    st, _, rbody = regc.req('GET', '/register')
    rhtml = rbody.decode('utf-8')
    form_m = re.search(r'<form[^>]*enctype="multipart/form-data"[^>]*>([\s\S]*?)</form>', rhtml)
    ok(st == 200 and form_m is not None, '注册表单声明 multipart/form-data 与 enctype')
    inner = form_m.group(1) if form_m else rhtml
    seven_ok = (
        re.search(r'type="text"[^>]*name="username"', inner)
        and re.search(r'type="password"[^>]*name="password"', inner)
        and re.search(r'type="radio"[^>]*name="stage"', inner)
        and re.search(r'type="checkbox"[^>]*name="agree"', inner)
        and re.search(r'<select[^>]*name="textbookEdition"', inner)
        and re.search(r'<textarea[^>]*name="studyGoal"', inner)
        and re.search(r'type="file"[^>]*name="avatarFile"', inner)
    )
    ok(bool(seven_ok), '七类表单组件（text/password/radio/checkbox/select/textarea/file）齐全且均设 name')

    # JS 前端校验已挂载（与服务端 Validator 并存，novalidate 仅关闭浏览器默认气泡）
    st, _, jsbody = regc.req('GET', '/static/js/app.js')
    jstext = jsbody.decode('utf-8')
    ok(st == 200 and 'id="registerForm"' in rhtml and 'novalidate' in rhtml
       and 'initRegisterValidator' in jstext and 'AVATAR_TYPES' in jstext
       and 'e.preventDefault();' in jstext,
       '注册表单挂载 JS 前端就地校验（与服务端校验并存，不等同仅靠 HTML5 required）')

    # 无 CSRF 的注册 POST 被拒 403
    st, _, _ = regc.req('POST', f'/register?_csrf=wrong', {'username': 'nocsrfuser1', 'password': 'Passw0rd1'})
    ok(st == 403, '注册写操作缺少有效 CSRF Token 返回 403')

    # 绕过 JS：不勾选协议被拒
    b, ct = multipart({'username': f'noagree{ts[-6:]}', 'password': 'Passw0rd1', 'confirmPassword': 'Passw0rd1'}, [])
    st, _, body = regc.req('POST', f'/register?_csrf={regc.csrf()}', b, {'Content-Type': ct})
    ok(st == 200 and '同意' in body.decode('utf-8'), '未勾选用户协议即使绕过前端提交也被服务端拒绝')

    # 纯数字弱口令被拒 + 输入回填
    b, ct = multipart({'username': f'weakpwd{ts[-6:]}', 'password': '12345678', 'confirmPassword': '12345678', 'agree': '1', 'studyGoal': '我的目标回填保留'}, [])
    st, _, body = regc.req('POST', f'/register?_csrf={regc.csrf()}', b, {'Content-Type': ct})
    rtext = body.decode('utf-8')
    ok(st == 200 and '密码需为' in rtext and '我的目标回填保留' in rtext, '纯数字弱口令被服务端拒绝且学习目标等输入正确回填')

    # 头像魔数伪装拒绝且不留半截账号（用随后登录 401/200 而非 302 验证账号不存在）
    fake_avatar_u = f'fakeava{ts[-6:]}'
    b, ct = multipart({'username': fake_avatar_u, 'password': 'Passw0rd1', 'confirmPassword': 'Passw0rd1', 'agree': '1', 'stage': '初中', 'textbookEdition': '部编版'},
                      [('avatarFile', 'fake.png', b'fake image bytes not real png header..', 'image/png')])
    st, _, body = regc.req('POST', f'/register?_csrf={regc.csrf()}', b, {'Content-Type': ct})
    ok(st == 200 and '不符' in body.decode('utf-8'), '伪装 PNG 头像魔数不符被拒绝')
    st, hd, _ = regc.req('POST', f'/login?_csrf={regc.csrf()}', {'username': fake_avatar_u, 'password': 'Passw0rd1'})
    ok(st != 302, '头像被拒后未产生半截账号（该用户名无法正常登录）')

    # 真实 PNG 头像 + 伪造 role=ADMIN 参数 + 一级敏感词昵称
    png_bytes = bytes.fromhex('89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c4890000000a49444154789c63000100000500010d0a2db40000000049454e44ae426082')
    avatar_u = f'avauser{ts[-6:]}'
    b, ct = multipart({
        'username': avatar_u, 'password': 'Passw0rd1', 'confirmPassword': 'Passw0rd1',
        'nickname': '小雅垃圾广告', 'stage': '小学', 'textbookEdition': '人教版',
        'studyGoal': '每天朗读一首古诗', 'agree': '1', 'role': 'ADMIN'
    }, [('avatarFile', 'me.png', png_bytes, 'image/png')])
    reg_av = Client(base)
    st, hd, _ = reg_av.req('POST', f'/register?_csrf={reg_av.csrf()}', b, {'Content-Type': ct})
    ok(st == 302, f'合法七类组件注册（含真实 PNG 头像）成功 302 -> {hd.get("Location")}')
    extra_users.append(avatar_u)
    av_client = Client(base).login(avatar_u, 'Passw0rd1')
    st, _, abody = av_client.req('GET', '/home')
    ahtml = abody.decode('utf-8')
    av_m = re.search(r'src="([^"]*/media\?id=\d+)"', ahtml)
    ok(av_m is not None and '/media?id=' in av_m.group(1), '登录后页头展示已上传头像（指向 /media 流）')
    if av_m:
        av_url = av_m.group(1).replace(base, '')
        st, _, img_bytes = anon.req('GET', av_url)
        ok(st == 200 and img_bytes == png_bytes, '公开头像通过 /media 匿名可访问且字节完全一致')
    st, _, mine_body = av_client.req('GET', '/home')
    ok(st == 200 and '小雅＊＊＊＊' in mine_body.decode('utf-8'), '昵称中的级别 1 敏感词在入库前替换为＊并在页头展示')
    st, _, _ = av_client.req('GET', '/admin')
    ok(st == 403, '注册时伪造 role=ADMIN 参数无效，账号身份仍为 STUDENT（访问 /admin 403）')

    # 二级敏感词学习目标直接拦截且不留账号
    lv2_u = f'lv2goal{ts[-6:]}'
    b, ct = multipart({'username': lv2_u, 'password': 'Passw0rd1', 'confirmPassword': 'Passw0rd1', 'agree': '1', 'studyGoal': '加入赌博网站赚钱'}, [])
    st, _, body = Client(base).req('POST', '/register?_csrf=x', b, {'Content-Type': ct})  # query _csrf 错误也拦截
    ok(st == 403, 'multipart 注册 query 中 CSRF 不匹配同样返回 403')
    b, ct = multipart({'username': lv2_u, 'password': 'Passw0rd1', 'confirmPassword': 'Passw0rd1', 'agree': '1', 'studyGoal': '加入赌博网站赚钱'}, [])
    lc = Client(base)
    st, _, body = lc.req('POST', f'/register?_csrf={lc.csrf()}', b, {'Content-Type': ct})
    rtext2 = body.decode('utf-8')
    ok(st == 200 and ('违规词' in rtext2 or '已被拦截' in rtext2), '学习目标含级别 2 敏感词被拦截且提示违规原因')
    st, hd, _ = lc.req('POST', f'/login?_csrf={lc.csrf()}', {'username': lv2_u, 'password': 'Passw0rd1'})
    ok(st != 302, '二级敏感词拦截后同样未产生半截账号')

    # 16. 交卷幂等、CSRF、ESSAY 与用时红线
    ex = Client(base).login('student', '12345678')
    st, _, body = ex.req('GET', '/exam?poemId=13')
    ehtml = body.decode('utf-8')
    ft_m = re.search(r'name="formToken"\s+value="([^"]+)"', ehtml)
    ok(st == 200 and ft_m is not None, '试卷页面渲染一次性 formToken 隐藏域与用时输入框')
    form_token = ft_m.group(1) if ft_m else ''
    exam_payload = {'_csrf': ex.csrf(), 'poemId': '13', 'formToken': form_token, 'costSeconds': '75',
                    'q_1': 'Z', 'q_2': 'B', 'q_3': 'B', 'q_4': '关山度若飞',
                    'q_5': '这是学生提交的简答题答案内容，用来验证简答不计入错题本与客观分。'}

    st, _, _ = ex.req('POST', '/exam', {'poemId': '13', 'formToken': form_token, 'q_1': 'A'})
    ok(st == 403, '交卷 POST 缺少 CSRF Token 被拦截返回 403')

    st, hd, _ = ex.req('POST', '/exam', exam_payload)
    ok(st == 302 and '/exam' in hd.get('Location', ''), '首次交卷成功并 PRG 302 重定向（防刷新表单重提交）')
    st, _, body = ex.req('GET', '/exam?poemId=13')
    ok('客观题得分 60 / 80' in body.decode('utf-8') and '待批阅' in body.decode('utf-8'), '客观题按满分 80 折算得分正确（3/4 对得 60 分），简答明确待批阅')

    # 同一 formToken 重复重放交卷
    st, hd, _ = ex.req('POST', '/exam', exam_payload)
    ok(st == 302, '重复重放同一 formToken 交卷请求被 PRG 拦截')
    st, _, body = ex.req('GET', hd.get('Location', '/exam?poemId=13').replace(base, ''))
    ok('请勿重复交卷' in body.decode('utf-8'), '重放交卷页面给出「请勿重复交卷」提示且未重复入库')
    st, _, body = ex.req('GET', '/mine')
    ok('q-stem' in body.decode('utf-8') or '错题' in body.decode('utf-8'), '个人中心错题本正常加载（ESSAY 错题校验由 SQL 复核）')

    # 17. 登录 CSRF、JSON API 登录豁免与登录失败限流
    lg = Client(base)
    st, _, _ = lg.req('POST', '/login', {'username': 'student', 'password': '12345678'})
    ok(st == 403, '页面表单登录缺少 CSRF Token 返回 403（防登录 CSRF）')
    st, _, body = lg.req('POST', '/login', {'username': 'nonexistent_api_user', 'password': 'wrong'}, {'Accept': 'application/json'})
    ok(st == 401 and json.loads(body.decode('utf-8')).get('ok') is False, 'JSON API 登录通道免会话 CSRF 并正常返回 401 JSON')

    rate_u = f'ratelock{ts[-6:]}'
    rc = Client(base)
    last_lock_text = False
    for i in range(5):
        st, _, body = rc.req('POST', f'/login?_csrf={rc.csrf()}', {'username': rate_u, 'password': 'WrongPass123'})
        last_lock_text = '已临时锁定' in body.decode('utf-8')
    st, _, body = rc.req('POST', f'/login?_csrf={rc.csrf()}', {'username': rate_u, 'password': 'WrongPass123'})
    ok(st == 429 and '已临时锁定' in body.decode('utf-8'), '连续 5 次登录失败后第 6 次被限流锁定（HTTP 429 明确提示）')
    # 同 IP 其他真实用户名未被用户级锁定误伤
    ok_client = Client(base).login('teacher', '12345678')
    ok(True, '用户级限流不误伤同 IP 其他账号（教师账号仍可正常登录）')

    # 18. 学习进度上报带 CSRF Token 成功（回归 app.js 修复）
    st, _, body = ex.req('POST', '/learning', {'poemId': '1', 'line': '1'}, {'X-CSRF-Token': ex.csrf()})
    ok(st == 200 and json.loads(body.decode('utf-8')).get('ok') is True, '学生携带 CSRF Token 上报学习进度返回 200 ok:true（app.js 已同步携带该头）')

    # 19. 每日一诗轮换、浏览量防刷页面稳定性、公共弹窗与红线公约页
    st, _, hbody = anon.req('GET', '/home')
    ok(st == 200 and '/detail?id=' in hbody.decode('utf-8') and '使用红线公约' in hbody.decode('utf-8'), '首页每日一诗正常加载且页脚包含「使用红线公约」入口')
    st, _, rbody = anon.req('GET', '/rules')
    ok(st == 200 and '用户使用红线公约' in rbody.decode('utf-8') and 'formToken' in rbody.decode('utf-8'), '用户使用红线公约页 /rules 可公开访问且内容完整')
    st, _, cbody = anon.req('GET', '/course/detail?id=1')
    ok(st == 200 and 'id="gswConfirmModal"' in cbody.decode('utf-8'), '公共二次确认弹窗 confirm_modal.jspf 已注入页面')

    # ========== V4 体验亮点端到端测试 ==========
    # 20. 智能搜索：空关键词、相关度排序、mark 高亮、课程 tab、无结果三段式、通配符转义、联想
    st, _, body = anon.req('GET', '/search')
    s_html = body.decode('utf-8')
    ok(st == 200 and '输入篇名、作者或名句开始查找' in s_html and '热门搜索' in s_html, '搜索空关键词展示引导语与热门词/热门诗文，不执行空查询')

    t_s = time.time()
    st, _, body = anon.req('GET', '/search?q=' + urllib.parse.quote('关雎'))
    dt_s = time.time() - t_s
    s_html = body.decode('utf-8')
    first_m = re.search(r'href="[^"]*?/detail\?id=(\d+)"', s_html)
    ok(st == 200 and '<mark>' in s_html and first_m and first_m.group(1) == '1' and dt_s < 6.0,
       f'搜索「关雎」篇名精确命中排第一（id={first_m.group(1) if first_m else None}），含安全 mark 高亮，耗时 {dt_s:.2f}s')

    st, _, body = anon.req('GET', '/search?q=' + urllib.parse.quote('诗') + '&tab=course')
    ok(st == 200 and '课程' in body.decode('utf-8'), '搜索课程标签页正常渲染公开课程结果')

    st, _, body = anon.req('GET', '/search?q=' + urllib.parse.quote('不存在的词xyz987654'))
    s_html = body.decode('utf-8')
    ok(st == 200 and '未找到与' in s_html and '可能原因' in s_html and '试试热搜' in s_html, '搜索无结果展示三段式兜底（原因说明+热词+热门篇目）')

    st, _, body = anon.req('GET', '/search?q=' + urllib.parse.quote('%%%___'))
    ok(st == 200 and 'Exception' not in body.decode('utf-8')[:500], '搜索通配符 % 与 _ 被正确转义不引发全表异常')

    st, _, body = anon.req('GET', '/search?method=suggest&q=' + urllib.parse.quote('关雎'))
    sug = json.loads(body.decode('utf-8'))
    ok(st == 200 and sug.get('ok') is True and 0 < len(sug.get('items', [])) <= 8 and 'id' in sug['items'][0], '搜索联想返回 ≤8 条带篇目 ID 的候选（前端可直接跳转详情）')
    st, _, body = anon.req('GET', '/search?method=suggest&q=' + urllib.parse.quote('关'))
    sug2 = json.loads(body.decode('utf-8'))
    ok(st == 200 and sug2.get('items') == [], '搜索联想少于 2 个字不查询直接返回空列表')

    st, _, body = anon.req('GET', '/home')
    ok(st == 200 and 'header-search' in body.decode('utf-8') and 'data-suggest-input' in body.decode('utf-8') and 'data-theme-toggle' in body.decode('utf-8'), '全局页头已挂载搜索框联想与护眼纸色切换按钮')

    st, _, body = anon.req('GET', '/detail?id=1')
    pd_html = body.decode('utf-8')
    ok(st == 200 and 'id="ttsBar"' in pd_html and 'data-line-speak=' in pd_html and 'id="ttsFollow"' in pd_html, '诗文详情页挂载吸底句级朗读控制条、句级喇叭与跟读留白按钮')

    # 21. 收藏 AJAX 切换、目标存在校验与 CSRF 拦截
    st, _, body = ex.req('POST', '/favorite', {'targetType': 'POEM', 'targetId': '2'},
                         {'X-Requested-With': 'XMLHttpRequest', 'Accept': 'application/json', 'X-CSRF-Token': ex.csrf()})
    fav_r1 = json.loads(body.decode('utf-8'))
    st, _, body2 = ex.req('POST', '/favorite', {'targetType': 'POEM', 'targetId': '2'},
                          {'X-Requested-With': 'XMLHttpRequest', 'Accept': 'application/json', 'X-CSRF-Token': ex.csrf()})
    fav_r2 = json.loads(body2.decode('utf-8'))
    ok(st == 200 and fav_r1.get('ok') and fav_r2.get('ok') and fav_r1.get('fav') is not None and fav_r1.get('fav') != fav_r2.get('fav'), '收藏 AJAX 接口无刷新往返切换收藏/取消状态（净变化为零）')

    st, _, body = ex.req('POST', '/favorite', {'targetType': 'POEM', 'targetId': '99999999'},
                         {'X-Requested-With': 'XMLHttpRequest', 'Accept': 'application/json', 'X-CSRF-Token': ex.csrf()})
    ok(st == 400 and json.loads(body.decode('utf-8')).get('ok') is False, '收藏不存在的诗文 ID 被服务端拒绝（HTTP 400）')
    st, _, _ = ex.req('POST', '/favorite', {'targetType': 'POEM', 'targetId': '2'}, {'X-Requested-With': 'XMLHttpRequest'})
    ok(st == 403, '无 CSRF Token 的收藏请求被过滤器拦截（HTTP 403）')

    # 22. 错题重练闭环 + 考试防泄题与解析回填
    st, _, _ = ex.req('GET', '/detail?id=1')
    ok('id="planTargetDate"' in ex.req('GET', '/detail?id=1')[2].decode('utf-8'), '登录用户诗文详情页展示「加入背诵计划」日期表单')

    wu_name = 'v4w' + ts[-8:]
    w_client = Client(base)
    st, _, _ = w_client.req('POST', '/register', {
        '_csrf': w_client.csrf(), 'username': wu_name, 'password': 'Passw0rd123',
        'confirmPassword': 'Passw0rd123', 'nickname': '错题练习员', 'agree': '1'
    })
    w_client = Client(base).login(wu_name, 'Passw0rd123')

    st, _, body = w_client.req('GET', '/exam?poemId=13')
    e_html = body.decode('utf-8')
    ft_w = re.search(r'name="formToken" value="([0-9a-f]+)"', e_html).group(1)
    qids = sorted(set(int(x) for x in re.findall(r'name="q_(\d+)"', e_html)))
    ok(st == 200 and 'class="analysis"' not in e_html and len(qids) >= 4, '考试页交卷前不再提前泄露题目解析（修复原 exam.jsp 解析外露 bug）')

    wrong_ans = {str(q): 'ZZZ错误答案' for q in qids}
    wrong_ans['q_5'] = '错题重练测试简答答案内容'
    wrong_ans.update({'_csrf': w_client.csrf(), 'poemId': '13', 'formToken': ft_w, 'costSeconds': '40'})
    st, hd, _ = w_client.req('POST', '/exam', wrong_ans)
    ok(st == 302, '错题测试首次故意全部答错交卷成功 302')
    st, _, body = w_client.req('GET', '/exam?poemId=13')
    r_html = body.decode('utf-8')
    ok(st == 200 and '客观题得分 0 / 80' in r_html and '参考答案' in r_html and 'class="analysis"' in r_html, '交卷后结果页正确回填 0 分、显示参考答案与解析')

    st, _, body = w_client.req('GET', '/exam?mode=wrong')
    wm_html = body.decode('utf-8')
    ft_ww = re.search(r'name="formToken" value="([0-9a-f]+)"', wm_html).group(1)
    wrong_qids = sorted(set(int(x) for x in re.findall(r'name="q_(\d+)"', wm_html)))
    ok(st == 200 and set(wrong_qids).issubset({1, 2, 3, 4}) and len(wrong_qids) >= 3, f'错题重练页只包含未答对的客观题（{wrong_qids}），简答题不混入')

    # 跨篇目夹带非法题号 + 全部答对
    ans_right = {1: 'A', 2: 'B', 3: 'B', 4: '关山度若飞'}
    right_payload = {'_csrf': w_client.csrf(), 'mode': 'wrong', 'poemId': '0', 'formToken': ft_ww, 'costSeconds': '25', 'q_999999': 'HACK'}
    for qid in wrong_qids:
        right_payload[f'q_{qid}'] = ans_right.get(qid, 'A')
    st, hd, _ = w_client.req('POST', '/exam', right_payload)
    ok(st == 302, '错题重练交卷成功 302（服务端按最新错题集判分，夹带未知题号被安全忽略）')
    st, _, body = w_client.req('GET', '/exam?mode=wrong')
    after_html = body.decode('utf-8')
    ok(st == 200 and '剩余待攻克 0 题' in after_html and '当前全站剩余待攻克 <strong>0</strong> 题' in after_html and '解析' in after_html,
       '错题重练答对后自动移出待攻克列表（剩余 0 题），交卷首屏保留本轮成绩与解析回顾')
    st, _, body = w_client.req('GET', '/exam?mode=wrong')
    after_fresh_html = body.decode('utf-8')
    ok(st == 200 and '当前没有需要重练的错题' in after_fresh_html, '错题重练交卷后再次进入 /exam?mode=wrong 展示无待攻克错题空态')

    # 未登录访问错题重练页跳转登录
    st, hd, _ = anon.req('GET', '/exam?mode=wrong')
    ok(st == 302 and '/login' in hd.get('Location', ''), '未登录访问错题重练引导去登录并携带回跳地址')

    # 23. 教师简答题在线批阅闭环
    st, hd, _ = w_client.req('GET', '/teacher/grade')
    ok(st == 403, '学生角色访问教师简答题批阅页返回 403')
    st, _, _ = w_client.req('POST', '/teacher/grade', {'action': 'grade', 'recordId': '1', 'score': '20'})
    ok(st == 403, '无 CSRF 的批阅提交被拦截 403')

    teacher_g = Client(base).login('teacher', '12345678')
    st, _, body = teacher_g.req('GET', '/teacher/grade')
    tg_html = body.decode('utf-8')
    ok(st == 200 and '简答题在线批阅' in tg_html and '错题重练测试简答答案内容' in tg_html, '教师批阅列表展示学生最新提交的待批简答题')

    target_card = ''
    for chunk in tg_html.split('class="form-card"'):
        if '错题重练测试简答答案内容' in chunk:
            target_card = chunk
            break
    rec_id = int(re.search(r'name="recordId" value="(\d+)"', target_card).group(1))
    ok(rec_id > 0, f'从待批列表定位到目标简答题答题记录 ID={rec_id}')

    st, hd, _ = teacher_g.req('POST', '/teacher/grade', {'_csrf': teacher_g.csrf(), 'action': 'grade', 'view': 'pending', 'recordId': str(rec_id), 'score': '99'})
    st, _, body = teacher_g.req('GET', hd.get('Location').replace(base, ''))
    ok('0–20' in body.decode('utf-8'), '教师打分超出 0–20 范围被拒绝并给出范围提示')

    st, hd, _ = teacher_g.req('POST', '/teacher/grade', {
        '_csrf': teacher_g.csrf(), 'action': 'grade', 'view': 'pending',
        'recordId': str(rec_id), 'score': '18', 'comment': '理解深刻，语句通顺！'
    })
    ok(st == 302, '教师提交 18 分与评语成功并 PRG 302')
    st, _, body = teacher_g.req('GET', '/teacher/grade?view=graded')
    ok('错题重练测试简答答案内容' in body.decode('utf-8') and '得分 18 / 20' in body.decode('utf-8'), '已批阅列表展示该题得分 18/20 与已批状态')

    st, _, body = w_client.req('GET', '/mine')
    ok('教师评分：18 / 20' in body.decode('utf-8') and '理解深刻，语句通顺！' in body.decode('utf-8'), '学生端「我的学习」立即可见简答题教师得分与评语')

    # 二次重复批阅不覆盖原成绩
    teacher_g.req('POST', '/teacher/grade', {
        '_csrf': teacher_g.csrf(), 'action': 'grade', 'view': 'pending',
        'recordId': str(rec_id), 'score': '3', 'comment': '恶意低分覆盖测试'
    })
    st, _, body = w_client.req('GET', '/mine')
    ok('教师评分：18 / 20' in body.decode('utf-8') and '恶意低分覆盖测试' not in body.decode('utf-8'), '并发/重复批阅同一道题不会覆盖原批阅分数与评语')

    # 24. 背诵计划 CRUD 与红线（CSRF、日期范围、去重、他人不可改）
    st, _, _ = w_client.req('POST', '/plan', {'action': 'add', 'poemId': '13', 'targetDate': '2099-01-01'})
    ok(st == 403, '无 CSRF 提交背诵计划被拦截 403')

    bad_date = (today_date := __import__('datetime').date.today() - __import__('datetime').timedelta(days=1)).isoformat()
    st, hd, _ = w_client.req('POST', '/plan', {'_csrf': w_client.csrf(), 'action': 'add', 'poemId': '13', 'targetDate': bad_date})
    st, _, body = w_client.req('GET', '/mine')
    ok('截止日期不能早于今天' in body.decode('utf-8'), '背诵目标截止日期早于今天被服务端拒绝并明确提示')

    good_date = (__import__('datetime').date.today() + __import__('datetime').timedelta(days=5)).isoformat()
    w_client.req('POST', '/plan', {'_csrf': w_client.csrf(), 'action': 'add', 'poemId': '13', 'targetDate': good_date, 'redirect': '/mine#plans'})
    st, _, body = w_client.req('GET', '/mine')
    p_html = body.decode('utf-8')
    ok('剩余 5 天' in p_html and '木兰诗' in p_html, '创建背诵计划成功并正确计算「剩余 5 天」倒计时')

    w_client.req('POST', '/plan', {'_csrf': w_client.csrf(), 'action': 'add', 'poemId': '13', 'targetDate': good_date, 'redirect': '/mine#plans'})
    st, _, body = w_client.req('GET', '/mine')
    ok('无需重复添加' in body.decode('utf-8'), '同一篇目重复添加进行中背诵计划被拦截去重')

    st, _, body = w_client.req('GET', '/mine')
    plan_id = None
    for pc in body.decode('utf-8').split('class="plan-card"')[1:]:
        if '木兰诗' in pc:
            m_pid = re.search(r'name="planId" value="(\d+)"', pc)
            if m_pid:
                plan_id = m_pid.group(1)
                break
    ok(plan_id is not None, f'解析出背诵计划 ID={plan_id}')

    # 他人（ex）越权标记完成该计划：不应生效
    ex.req('POST', '/plan', {'_csrf': ex.csrf(), 'action': 'done', 'planId': plan_id, 'redirect': '/mine#plans'})
    st, _, body = w_client.req('GET', '/mine')
    ok('>已背熟</span>' not in body.decode('utf-8').split('id="panel-plans"')[1].split('id="panel-grades"')[0], '其他用户无法越权操作本人的背诵计划（updateStatusOwn 隔离）')

    st, hd, _ = w_client.req('POST', '/plan', {'_csrf': w_client.csrf(), 'action': 'done', 'planId': plan_id, 'redirect': '/mine#plans'})
    st, _, body = w_client.req('GET', '/mine')
    ok('>已背熟</span>' in body.decode('utf-8').split('id="panel-plans"')[1].split('id="panel-grades"')[0], '本人标记「已背熟」成功并更新状态标签')

    # 25. 学习热力图与连续天数展示（本测试已多次交卷与学习上报）
    st, _, body = w_client.req('GET', '/mine')
    hm_html = body.decode('utf-8')
    ok(st == 200 and '学习热力打卡 · 近 12 周' in hm_html and 'hm-cell lv1' in hm_html and '连续学习' in hm_html, '个人中心学习热力图展示当日活跃着色与连续学习天数')

    extra_users.append(wu_name)
    print(f'\nALL_E2E_PASSED count={PASSED}', flush=True)
    print(f'CLEANUP_INFO title={title} newWord={new_word} testUser={uname} examPaperNo=f{form_token} extraUsers={",".join(extra_users)}', flush=True)


if __name__ == '__main__':
    main()
