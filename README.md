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
```
该脚本幂等、不删除任何表或数据，会为 `course` 补齐审核字段并把存量课程默认标记为已审核（保持原可见性）。全新安装可直接执行 `01_create.sql` + `02_data.sql`。

## 部署注意（大文件上传）
- 若前置 Nginx，请保持 `client_max_body_size 90m;`（已在 `deploy/nginx-gsw.conf` 配置）。
- 建议将 Tomcat `conf/server.xml` 中 HTTP Connector 的 `maxSwallowSize` 调大（如 `-1` 或 `100000000`），确保超限时浏览器能完整收到友好错误提示而非连接被重置。
- 数据库密码与上传路径支持环境变量覆盖：`GSW_DB_URL`、`GSW_DB_USERNAME`、`GSW_DB_PASSWORD`、`GSW_UPLOAD_DIR`，无需把真实密码写入仓库。

## 测试
- `tests/UnitChecks.java`：纯 Java 断言测试（无外部依赖），覆盖 `UploadUtil`（扩展名/MIME/魔数/大小）、`RangeUtil`（边界/后缀/416 场景）、`PageBean`、`WebUtil.safeRedirect` 等。
- `tests/e2e_smoke.py`：端到端 HTTP 集成测试（Python 标准库），覆盖上传拒绝 81MB 超限与伪装文件、视频播放 Range 206、课程送审与管理员审核通过/驳回、权限与 CSRF、敏感词过滤与后台即时生效、评论/笔记审核、用户禁用等。
