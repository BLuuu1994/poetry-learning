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
