#!/usr/bin/env bash
# =====================================================
# 古诗文讲解学习网站 —— Ubuntu 22.04 服务器环境初始化
# 适用：腾讯云轻量应用服务器 2核4G，Linux Ubuntu 22.04
# 用法：
#   1) 把 db/01_create.sql、db/02_data.sql 上传到 /root/gsw-sql/
#   2) 把本文件和 nginx-gsw.conf 上传到 /root/gsw-deploy/
#   3) sudo bash /root/gsw-deploy/server-setup.sh
# =====================================================
set -euo pipefail

if [[ $EUID -ne 0 ]]; then
  echo "请用 root 执行：sudo bash $0"; exit 1
fi

read -rsp "请设置数据库用户 gsw 的强密码（不会回显）: " DB_PASS
echo
if [[ ${#DB_PASS} -lt 12 ]]; then
  echo "密码至少 12 位，请重新执行。"; exit 1
fi
DB_PASS_ESC="${DB_PASS//\'/\'\'}"

echo "[1/8] 创建 2GB Swap（2核4G 防止内存抖动）"
if ! swapon --show | grep -q '/swapfile'; then
  dd if=/dev/zero of=/swapfile bs=1M count=2048 status=none
  chmod 600 /swapfile
  mkswap /swapfile >/dev/null
  swapon /swapfile
  grep -q '/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

echo "[2/8] 安装 JDK 11 + Tomcat 9 + MySQL 8 + Nginx"
export DEBIAN_FRONTEND=noninteractive
apt update -qq
apt install -y -qq openjdk-11-jdk tomcat9 mysql-server nginx

echo "[3/8] 调优 Tomcat JVM（-Xmx768m，避开与 MySQL 抢内存）"
if ! grep -q '^JAVA_OPTS=' /etc/default/tomcat9; then
  echo 'JAVA_OPTS="-Djava.awt.headless=true -Xms256m -Xmx768m -XX:MaxMetaspaceSize=256m"' >> /etc/default/tomcat9
fi

echo "[4/8] 调优 MySQL 8（仅监听本机 + 256M 缓冲池）"
CNF=/etc/mysql/mysql.conf.d/mysqld.cnf
if ! grep -q 'innodb_buffer_pool_size' "$CNF"; then
  sed -i '/^\[mysqld\]/a innodb_buffer_pool_size = 256M\ncharacter-set-server = utf8mb4\ncollation-server = utf8mb4_general_ci' "$CNF"
fi
systemctl restart mysql

echo "[5/8] 创建数据库与专用账号"
mysql -u root <<SQL
CREATE DATABASE IF NOT EXISTS gsw_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE USER IF NOT EXISTS 'gsw'@'localhost' IDENTIFIED BY '${DB_PASS_ESC}';
GRANT ALL PRIVILEGES ON gsw_db.* TO 'gsw'@'localhost';
FLUSH PRIVILEGES;
SQL

echo "[6/8] 导入建表与演示数据"
if [[ -f /root/gsw-sql/01_create.sql && -f /root/gsw-sql/02_data.sql ]]; then
  mysql -u root < /root/gsw-sql/01_create.sql
  mysql -u root < /root/gsw-sql/02_data.sql
  echo "已导入 22 张表与演示数据。请尽快修改演示账号密码（见操作手册）。"
else
  echo "跳过：未找到 /root/gsw-sql/01_create.sql 与 02_data.sql"
fi
mysql -u root -e "SHOW TABLES FROM gsw_db;" | wc -l

echo "[7/8] 配置 Nginx 反向代理"
if [[ -f /root/gsw-deploy/nginx-gsw.conf ]]; then
  cp /root/gsw-deploy/nginx-gsw.conf /etc/nginx/sites-available/gsw
  ln -sf /etc/nginx/sites-available/gsw /etc/nginx/sites-enabled/gsw
  rm -f /etc/nginx/sites-enabled/default
  nginx -t
  systemctl reload nginx
else
  echo "跳过：未找到 nginx-gsw.conf"
fi

echo "[8/8] 启动服务并设置开机自启"
systemctl enable --now tomcat9 nginx mysql
systemctl restart tomcat9

echo "=== 环境就绪 ==="
echo "验证：curl -I http://127.0.0.1:8080/ 应返回 302 跳转 /home"
echo "下一步：上传 gsw.war 到 /var/lib/tomcat9/webapps/ROOT.war，然后 systemctl restart tomcat9"
