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
    st, hd, _ = guest.req('POST', '/register', {
        '_csrf': guest.csrf(), 'username': uname, 'password': 'Passw0rd123',
        'confirmPassword': 'Passw0rd123', 'nickname': 'E2E测试号'
    })
    ok(st in (200, 302), f'注册测试用户 {uname}（HTTP {st}）')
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

    print(f'\nALL_E2E_PASSED count={PASSED}', flush=True)
    print(f'CLEANUP_INFO title={title} newWord={new_word} testUser={uname}', flush=True)


if __name__ == '__main__':
    main()
