# poetry-learning（古诗文讲解学习网站）

一个基于 **Java Servlet / JSP + MySQL** 的古诗文学习网站，覆盖 1–12 年级统编版语文课本课内诗词，支持按朝代、体裁、课本册次筛选诗词、查看作者与解析、在线学习与测验。

## 技术栈
- 后端：Java（Servlet / JSP / JSTL），Maven 或 IDEA 项目结构
- 数据库：MySQL 8（`jdbc` 连接）
- 前端：JSP + 原生 CSS / JavaScript
- 依赖：Gson、JSTL、MySQL Connector/J（已放在 `WebContent/WEB-INF/lib`）

## 目录结构
- `src/`：Java 后端源码与 `db.properties` 数据库配置
- `WebContent/`：JSP 页面、静态资源、`WEB-INF/web.xml` 与依赖 jar
- `db/`：数据库建表脚本（`01_create.sql`）与初始/诗词数据（`02_data.sql`）
- `tools/`：诗词抓取、清洗、入库与课内诗词标记 Python 脚本
- `deploy/`：WAR 打包脚本、Nginx 配置、上线脚本与操作手册

## 快速开始
1. 安装 JDK 8+、Tomcat 8.5+/9、MySQL 8，并配置本机数据库连接。
2. 导入数据库：
   ```bash
   mysql -uroot -p < db/01_create.sql
   mysql -uroot -p < db/02_data.sql
   ```
3. 修改 `src/db.properties` 中的 `jdbc.username` 和 `jdbc.password` 为你本机的 MySQL 账号密码。
4. 使用 Tomcat 运行（可直接以 `WebContent` 为 Web 目录部署，或执行 `deploy/build-war.sh` 打包 WAR）。
5. 首次登录可使用初始账号：`admin`（管理员）、`teacher`（教师）、`student`（学生），生产部署后请及时修改默认密码。

## 协作
欢迎通过 Issues 或 Pull Requests 提交问题与改进。

## 教师视频上传与审核（V2）
- 教师工作台 `/teacher` 支持：新建/编辑课程、AJAX 上传视频/音频/封面（带实时进度条与失败原因）、关联诗文搜索多选、保存草稿、提交审核、上下架与二次确认删除。
- 上传安全：扩展名 + MIME + 文件头魔数三重白名单；UUID 重命名；存储于外置目录（默认 `${catalina.base}/gsw-uploads`，可用环境变量 `GSW_UPLOAD_DIR` 覆盖）；视频默认上限 80MB（`upload.maxVideoMb` 可调）。
- 媒体播放：`/media?id=<attachmentId>` 流式输出，支持 HTTP `Range` 断点续播；未公开/未审核课程的视频仅上传教师本人与管理员可访问。
- 审核状态：课程 `audit_status` 取 `PENDING / APPROVED / REJECTED`。教师提交发布后进入待审核（公众不可见）；管理员通过后上线；驳回退回草稿并附原因。
- 课程详情页提供 HTML5 播放器（自动恢复上次播放位置 + 登录后上报学习进度）与课程讨论区。

## 管理员系统（/admin）
- 仅 `ADMIN` 角色可访问（`AdminFilter` 拦截，未登录跳登录页，越权返回 403）。
- 功能模块：总览看板、课程与视频播放审核（通过 / 驳回原因 / 强制下架 / 删除违规课程）、诗文内容编辑与上下架（自动维护 `search_text`）、课程评论与公开笔记审核、用户禁用启用（禁用即吊销令牌，保护 ID=1 与当前登录管理员）、标签合并与新增、敏感词库（级别 1 替换「＊」，级别 2 拦截）与操作日志留痕。
- 写操作统一开启 CSRF 校验（表单隐藏域 `_csrf` 或请求头 `X-CSRF-Token`）；删除/下架/驳回均有前端二次确认与服务端校验。

## 数据库升级（老库无损升级）
```bash
mysql -uroot -p gsw_db < db/03_upgrade_video_admin.sql
mysql -uroot -p gsw_db < db/04_upgrade_redlines.sql
```
两个升级脚本均幂等、不删除业务数据：`03` 补齐课程审核字段并保留存量课程可见性；`04` 为 `sys_user` 补齐 `textbook_edition`、`study_goal`（注册七类组件落库字段），为 `answer_record` 增加 `(paper_no, question_id)` 唯一索引兜底防重复交卷。全新安装可直接执行 `01_create.sql` + `02_data.sql`。

## 用户使用红线与缺陷修复（V3）
以下红线均在**服务端强制执行**（页面同步提供 `/rules`《用户使用红线公约》说明页）：
- **注册七类组件与校验**：`register.jsp` 具备 text / password / radio / checkbox / select(教材版本) / textarea(学习目标) / file(头像) 七类带 `name` 组件；`Validator` 服务端兜底校验用户名、密码（8–64 位含字母数字且无空格）、昵称长度、邮箱格式、学段/教材版本白名单与协议勾选，失败回填原值（不回填密码）；昵称与学习目标经敏感词清洗；头像先通过图片大小/MIME/魔数预校验再建号，不产生半截账号；公开注册身份强制 `STUDENT`。
- **登录防暴力破解**：`LoginRateLimiter` 按真实 socket IP 计数（不信任外部伪造 `X-Forwarded-For`），单 IP+用户名 10 分钟失败 5 次锁定 10 分钟，单 IP 10 分钟失败 30 次亦锁定；登录成功清除用户维度失败计数。
- **交卷事务、幂等与判分语义**：整卷记录由 `AnswerDao.insertBatch` 在单一事务中批量写入，异常整体回滚；每次表单绑定会话一次性 `formToken`（原子消费、绑定用户与篇目）+ `answer_record(paper_no, question_id)` 唯一键双层防重；记录 `costSeconds`；ESSAY 简答题 `is_correct=-1`（待批阅），不进入错题本、不计入 80 分客观分。
- **CSRF 全覆盖**：覆盖 `/admin`、`/teacher`、`/note`、`/comment`、`/learning`、`/favorite`、`/exam`、`/register`、页面表单 `/login` 等写入口；携带 `Authorization: Bearer` 的请求由自定义头鉴权天然免疫 CSRF。修复了 `app.js` 学习进度上报漏带 CSRF Token 导致静默 403 的问题。
- **内容与数据卫生**：`HomeServlet` 每日一诗按日期在在线诗文中轮换（不再写死 ID 13，全部下架时优雅 404）；诗文/课程详情浏览量在同一会话内去重，防刷新刷量；`Cookie` 在 HTTPS 下自动带 `Secure`，`context.xml` 配置 `SameSite=Lax`；公共二次确认弹窗 `confirm_modal.jspf` 替代原生弹窗。
- **容器/角色红线**：公开注册不可获得管理权限；教师未公开课程仅本人与管理员可见；孤儿附件仅上传者与管理员可访问；用户头像（AVATAR）公开可读且只能经图片白名单上传。

## 测试
- `tests/UnitChecks.java`：纯 Java 断言测试（无外部依赖），覆盖 `UploadUtil`（扩展名/MIME/魔数/大小）、`RangeUtil`（边界/后缀/416 场景）、`PageBean`、`WebUtil.safeRedirect`、`Validator` 全字段校验与 `LoginRateLimiter` 锁定/解锁窗口。
- `tests/e2e_smoke.py`：真实 Tomcat + MySQL 端到端 HTTP 集成测试（Python 标准库），覆盖上传拒绝 81MB 超限与伪装文件、视频播放 Range 206、课程送审与管理员审核、权限与 CSRF（含 `/exam`、`/register`、`/login`）、敏感词过滤与后台即时生效、评论/笔记审核、用户禁用、注册七类组件与绕过 JS 非法值拒绝、伪造头像/伪造角色拦截、交卷一次性 formToken 防重放与 ESSAY 不进错题本、登录失败锁定、浏览量防刷与全量 JSP 页面渲染。

## 部署注意（大文件上传）
- 若前置 Nginx，请保持 `client_max_body_size 90m;`（已在 `deploy/nginx-gsw.conf` 配置）。
- 建议将 Tomcat `conf/server.xml` 中 HTTP Connector 的 `maxSwallowSize` 调大（如 `-1` 或 `100000000`），确保超限时浏览器能完整收到友好错误提示而非连接被重置。
- 数据库密码与上传路径支持环境变量覆盖：`GSW_DB_URL`、`GSW_DB_USERNAME`、`GSW_DB_PASSWORD`、`GSW_UPLOAD_DIR`，无需把真实密码写入仓库。

## 测试
- `tests/UnitChecks.java`：纯 Java 断言测试（无外部依赖），覆盖 `UploadUtil`（扩展名/MIME/魔数/大小）、`RangeUtil`（边界/后缀/416 场景）、`PageBean`、`WebUtil.safeRedirect` 等。
- `tests/e2e_smoke.py`：端到端 HTTP 集成测试（Python 标准库），覆盖上传拒绝 81MB 超限与伪装文件、视频播放 Range 206、课程送审与管理员审核通过/驳回、权限与 CSRF、敏感词过滤与后台即时生效、评论/笔记审核、用户禁用等。
