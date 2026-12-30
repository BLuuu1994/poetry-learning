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

## 环境版本组合（开题锁定，中途不得更换）
| 类别 | 锁定版本 | 说明 |
|---|---|---|
| JDK | **11**（Eclipse Temurin / OpenJDK 11） | 与 Servlet 4.0 与源码语法匹配 |
| Web 服务器 | **Apache Tomcat 9.x** | Servlet 4.0、`javax.*` 命名空间；不可换 Tomcat 10.1（`jakarta.*`） |
| 数据库 | **MySQL 8.x** | 统一 `utf8mb4` 字符集 |
| 开发工具 | **IDEA 社区版 + Smart Tomcat**（或 Eclipse 企业版） | 二选一，IDE 已配 Tomcat 时不再手工引入 servlet-api |
| 前端 | HTML5 + CSS3 + 原生 JavaScript | 样式基于原型 CSS，未引入 SPA 框架 |
| 模板 / 依赖 | **JSTL 1.2**（`http://java.sun.com/jsp/jstl/core`）、Gson、MySQL Connector/J 8.0.33 | 均已置于 `WebContent/WEB-INF/lib` |
| 建模文档 | XMind / draw.io / 墨刀 | 站点地图、流程图、线框图 |

## 快速开始
1. 按上表安装 **JDK 11 + Tomcat 9 + MySQL 8 + IDEA（Smart Tomcat）**，执行 `java -version`、`javac -version`，启动 Tomcat 访问 `http://localhost:8080/` 确认欢迎页；创建数据库 `gsw_db`（`utf8mb4`）。
2. 按顺序导入数据库脚本（全新库只需 `01` + `02` + 可选 `06`；老库依次补跑 `03`→`04`→`05`→`06`）：
   ```bash
   mysql -uroot -p gsw_db < db/01_create.sql
   mysql -uroot -p gsw_db < db/02_data.sql
   mysql -uroot -p gsw_db < db/03_upgrade_video_admin.sql
   mysql -uroot -p gsw_db < db/04_upgrade_redlines.sql
   mysql -uroot -p gsw_db < db/05_upgrade_experience.sql
   mysql -uroot -p gsw_db < db/06_fulltext_search.sql   # 可选但强烈建议，首次约 30–60 秒
   ```
3. 本机开发可修改 `src/db.properties` 的 `jdbc.username` / `jdbc.password`；**生产部署不要在文件里写明文密码**，统一通过环境变量注入 `GSW_DB_URL`、`GSW_DB_USERNAME`、`GSW_DB_PASSWORD`、`GSW_UPLOAD_DIR`、`GSW_AI_API_KEY`（`DbUtil` 优先读环境变量，`deploy/build-war.sh` 只打包脱敏模板）。
4. 使用 IDEA/Smart Tomcat 运行（或执行 `deploy/build-war.sh` 打包 WAR 部署到 Tomcat 9）；访问 `/hello` 应输出 `Hello, Servlet!`，访问 `/home` 进入首页。
5. 首次登录可使用初始账号：`admin`（管理员）、`teacher`（教师）、`student`（学生），**生产部署前必须修改默认口令并检查残留调试账号**。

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
mysql -uroot -p gsw_db < db/05_upgrade_experience.sql
# 可选但强烈建议：ngram 中文全文索引，开启名句正文毫秒级搜索
mysql -uroot -p gsw_db < db/06_fulltext_search.sql
```
升级脚本均幂等、不删除业务数据（可重复执行）：
- `03` 补齐课程审核字段并保留存量课程可见性；`04` 为 `sys_user` 补齐 `textbook_edition`、`study_goal`，为 `answer_record` 增加 `(paper_no, question_id)` 唯一索引兜底防重复交卷。
- `05` 为 `answer_record` 增加简答题批阅字段（`essay_score`、`teacher_comment`、`graded_by`、`graded_at`），新建背诵目标计划表 `study_plan` 与学习打卡热力表 `learning_daily`（并从历史答题记录回填）。
- `06` 在 `poem(search_text)` 上建立 MySQL `ngram` 中文全文索引 `ft_poem_search`（幂等检测）。在 37 万篇规模下首次建索引约需 30–60 秒（一次性操作）；**不执行 `06` 系统也可正常运行**，自动降级为仅扫描篇名/名句/作者的轻量检索（不扫 `search_text` 大字段，单字关键词同样走该降级路径）。
- 全新安装可直接执行 `01_create.sql`（已包含 V4 新表与新列）+ `02_data.sql`，再按需执行 `06`。

## 用户使用红线与缺陷修复（V3）
以下红线均在**服务端强制执行**（页面同步提供 `/rules`《用户使用红线公约》说明页）：
- **注册七类组件与双端校验**：`register.jsp` 具备 text / password / radio / checkbox / select(教材版本) / textarea(学习目标) / file(头像) 七类带 `name` 组件；`app.js` 的 `initRegisterValidator()` 提供与服务端等价的 **JavaScript 前端就地校验**（失焦/输入/提交就地提示、未通过不提交），`Validator` 服务端强制兜底校验用户名、密码（8–64 位含字母数字且无空格）、两次密码一致、昵称长度、邮箱格式、学段/教材版本白名单、学习目标长度与协议勾选，失败回填原值（不回填密码）；昵称与学习目标经敏感词清洗；头像先通过图片大小/MIME/魔数预校验再建号，不产生半截账号；公开注册身份强制 `STUDENT`。
- **登录防暴力破解**：`LoginRateLimiter` 按真实 socket IP 计数（不信任外部伪造 `X-Forwarded-For`），单 IP+用户名 10 分钟失败 5 次锁定 10 分钟，单 IP 10 分钟失败 30 次亦锁定；登录成功清除用户维度失败计数。
- **交卷事务、幂等与判分语义**：整卷记录由 `AnswerDao.insertBatch` 在单一事务中批量写入，异常整体回滚；每次表单绑定会话一次性 `formToken`（原子消费、绑定用户与篇目）+ `answer_record(paper_no, question_id)` 唯一键双层防重；记录 `costSeconds`；ESSAY 简答题 `is_correct=-1`（待批阅），不进入错题本、不计入 80 分客观分。
- **CSRF 全覆盖**：覆盖 `/admin`、`/teacher`、`/note`、`/comment`、`/learning`、`/favorite`、`/exam`、`/register`、页面表单 `/login` 等写入口；携带 `Authorization: Bearer` 的请求由自定义头鉴权天然免疫 CSRF。修复了 `app.js` 学习进度上报漏带 CSRF Token 导致静默 403 的问题。
- **内容与数据卫生**：`HomeServlet` 每日一诗按日期在在线诗文中轮换（不再写死 ID 13，全部下架时优雅 404）；诗文/课程详情浏览量在同一会话内去重，防刷新刷量；`Cookie` 在 HTTPS 下自动带 `Secure`，`context.xml` 配置 `SameSite=Lax`；公共二次确认弹窗 `confirm_modal.jspf` 替代原生弹窗。
- **容器/角色红线**：公开注册不可获得管理权限；教师未公开课程仅本人与管理员可见；孤儿附件仅上传者与管理员可访问；用户头像（AVATAR）公开可读且只能经图片白名单上传。

## 学习体验亮点（V4）
- **智能搜索与联想（`/search`）**：
  - 全局页头 + 首页搜索框支持 300ms 防抖联想下拉（`GET /search?method=suggest&q=`，≥2 字触发、最多 8 条、键盘上下选择、回车直达、Esc 关闭，纯 `textContent` 渲染防 XSS）。
  - 结果页支持诗文 / 公开课程双标签、朝代/体裁/学段筛选、相关度排序（标题精确 > 标题前缀 > 名句 > 作者 > 全文相关度）与 `fn:escapeXml` 后再插 `<mark>` 的安全高亮；热门搜索词结合 `search_log` 与默认词，空关键词给热门引导、无结果给「原因说明 + 试试热搜 + 热门篇目」三段式兜底。
  - **性能优化（ngram FULLTEXT）**：采用 `BOOLEAN MODE` 短语查询（`+"短语"` 要求所有词组连续命中），既避免自然语言模式把垃圾长词拆成「的词」造成假阳性，又纯走 `ft_poem_search` 索引（避免 `OR LIKE` 触发全表扫描）。实测 37 万篇规模下「关雎」搜索页整体 HTTP 耗时从原先 `LIKE '%kw%'` 扫 LOB 的 **9.79s 降到 0.03s**，联想接口从 **2.0s 降到约 4ms**；热门榜单走覆盖索引取主键再回表并加 10 分钟缓存。通配符 `%`/`_` 使用 `ESCAPE '!'` 转义，匿名用户不写搜索日志。
- **句级朗读控制条与阅读偏好记忆**：诗文详情页每句配小喇叭单句朗读；底部吸底控制条支持播放/暂停、停止、上一句/下一句、倍速切换、跟读留白（按句长与倍速计算留白时长）与单句循环；逐句高亮并平滑滚动，切句/停止时通过 `sessionId` 作废旧回调防串句；注释显隐与字号（标准/大/特大）持久化在 `localStorage`（基于浏览器 `SpeechSynthesis`，无需外部 API）。
- **错题重练闭环与考试防泄题**：
  - 按“每道题最新一次作答（`MAX(id)`）”判定待攻克错题，重练答对自动移出；支持 `/exam?mode=wrong` 跨篇目重练、`poemId` 按篇筛选、简答题不混入。
  - 重练交卷题目集由服务端实时重算（夹带未知题号被忽略），`paper_no` 以 `w` 开头区分；交卷首屏展示本轮成绩、我的答案、正确答案与解析，再次进入显示最新剩余错题或空态。
  - **修复原 `exam.jsp` 未交卷即渲染解析的问题**：现在交卷前绝不输出参考答案与解析 DOM，交卷后才回填展示。
- **教师简答题在线批阅（`/teacher/grade`）**：仅教师与管理员可访问；待批 / 已批分页切换，打分范围 0–20、评语 ≤480 字并经敏感词清洗；SQL 条件 `essay_score IS NULL` 保证重复/并发批阅不覆盖原分数；写 `operation_log` 留痕。学生在 `/mine#grades` 查看得分与评语及最近交卷批次。
- **背诵目标计划与学习热力打卡**：详情页或 `/mine#plans` 可添加目标篇目与截止日期（限今天至 +365 天，进行中最多 50 个、同篇去重），本人操作隔离，可标记「已背熟」或重开并计算倒计时/逾期状态。`/mine` 顶部展示近 12 周（84 格）纯 CSS 学习热力图、连续学习天数（今天未学但昨天活跃则保留从昨天起的连续记录）与待攻克/已攻克错题统计。
- **体验细节与修复**：收藏支持 AJAX 无刷新切换（带 CSRF 头，JS 失效时表单照常 PRG 提交；服务端校验诗文在线/课程公开防伪造 ID）；全局页头护眼纸色切换（CSS 变量 + head 内联脚本防刷新闪烁）；修复 `OnlineCounterListener` 在会话异常重复销毁后原子计数器变负、页脚出现“在线 -N 人”的 bug。

## 测试
- `tests/UnitChecks.java`：**73 项**纯 Java 断言（无外部测试框架），覆盖 `UploadUtil`、`RangeUtil`、`PageBean`、`WebUtil.safeRedirect`、`Validator`、`LoginRateLimiter`、`StudyStatsUtil`（连续天数/目标日期边界/热力分级）、`StudyPlan` 标签、`OnlineCounterListener` 非负计数与 `PoemDaoImpl.toBooleanQuery` 清洗。
- `tests/e2e_smoke.py`：**113 项**真实 Tomcat 9 + MySQL 8 端到端 HTTP 集成断言（Python 标准库），覆盖 V2 视频上传审核与后台管理、V3 安全红线与交卷幂等、V4 全部亮点（搜索排序/高亮/耗时、无结果与联想、错题重练闭环、简答打分防覆盖、背诵计划越权隔离与去重、热力打卡等）与注册前端校验挂载检查。
- `tests/register_frontend_check.js`：**19 项**纯 Node 无依赖的前端行为断言，在最小 DOM 上真实执行 `app.js`，验证空表单/弱口令/非法邮箱/超长目标/非法头像/协议未勾选均被 `preventDefault()` 拦截并就地提示、合法输入放行（与服务端 `Validator` 规则等价）。
- 运行方式：先启动独立测试 Tomcat，再执行 `python tests/e2e_smoke.py --base http://127.0.0.1:18080 --fixture build/e2e-fixtures/sample.mp4`；前端校验行为测试执行 `node tests/register_frontend_check.js`。

## AI 智能助教插件（V5）
全站页面右下角悬浮「问 AI」入口（`/ai/chat` 与 `/ai/status`），调用 **DeepSeek-V4.1-Flash** 模型（接口模型 ID：`deepseek-flash`）：
- **页面内容识别**：前端自动采集当前页面地址、标题、正文摘录、选中文字与练习页当前作答，随提问传给后端；回答结合当前页面，不重复询问页面已有信息。
- **题目解析**：结合题干、选项与作答讲解思路、答案与易错点；练习页逐题解析按题号对应。
- **网站导航**：模型可调用 `navigate` 工具生成可点击跳转按钮（服务端按站内路径白名单校验），回答中也可给出站内链接。
- **诗词创作背景**：优先调用 `search_poems` / `get_poem_detail` 查询站内 37 万+ 篇诗文、逐句注释、赏析、创作背景与作者介绍；站内资料不足时调用 `web_search` 联网搜索（Bing 中文结果解析）并标注来源。
- **学习任务指引与学习计划**：已登录用户可调用 `get_my_learning` 读取学习概况，`add_study_plan` 把篇目加入背诵计划（复用 `StudyService` 校验）；未登录时提示先登录。
- **语音能力**：浏览器 `SpeechRecognition` 中文语音输入（麦克风按钮，不支持时友好降级）；可切换 `SpeechSynthesis` 朗读 AI 回复。
- **交互与安全**：SSE 流式输出、工具调用进度提示、Markdown 安全渲染、会话历史（`sessionStorage`）；`/ai/chat` 纳入 CSRF 校验，按用户/IP 限流（每分钟 30 次），API Key 仅保存在服务端。
- **配置方式**：`src/ai.properties` 提供模型与参数模板（API Key 为占位符，不入库真实密钥）；实际 Key 通过环境变量 `GSW_AI_API_KEY`（可选 `GSW_AI_BASE_URL`、`GSW_AI_MODEL`、`GSW_AI_THINKING`）注入。例如启动 Tomcat 前设置：
  ```bash
  export GSW_AI_API_KEY=你的DeepSeek_API_Key
  ```
  未配置 Key 时助手会给出明确提示，不影响网站其他功能。

## 部署注意（大文件上传）
- 若前置 Nginx，请保持 `client_max_body_size 90m;`（已在 `deploy/nginx-gsw.conf` 配置）。
- 建议将 Tomcat `conf/server.xml` 中 HTTP Connector 的 `maxSwallowSize` 调大（如 `-1` 或 `100000000`），确保超限时浏览器能完整收到友好错误提示而非连接被重置。
- 数据库密码与上传路径支持环境变量覆盖：`GSW_DB_URL`、`GSW_DB_USERNAME`、`GSW_DB_PASSWORD`、`GSW_UPLOAD_DIR`，无需把真实密码写入仓库。
