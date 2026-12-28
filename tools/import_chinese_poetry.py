# -*- coding: utf-8 -*-
"""
把 chinese-poetry-master 中的诗词数据批量导入 gsw_db（保留原有演示数据）。

用法：
    python import_chinese_poetry.py [chinese-poetry 根目录] [--limit N]

说明：
- 导入诗词类数据集：全唐诗/全宋诗、宋词、元曲、五代诗词、诗经、楚辞、
  曹操诗集、纳兰性德、水墨唐诗、御定全唐詩；
- 论语、四书五经、幽梦影、蒙学等以散文/蒙学读本为主，不纳入诗文表；
- 按“标题 + 去空白正文”的 MD5 去重，重复篇目自动跳过，可重复执行。
"""
import glob
import hashlib
import json
import os
import re
import sys
from pathlib import Path

import pymysql

BASE_DIR = Path(__file__).resolve().parents[1]  # gsw/
DEFAULT_ROOT = Path(__file__).resolve().parents[2] / "chinese-poetry-master"
PROPS = BASE_DIR / "src" / "db.properties"


def load_db_conf():
    conf = {
        "host": "localhost", "port": 3306, "user": "root",
        "password": "", "database": "gsw_db", "charset": "utf8mb4",
        "autocommit": False,
    }
    if PROPS.exists():
        props = {}
        for line in PROPS.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            props[k.strip()] = v.strip()
        url = props.get("jdbc.url", "")
        m = re.search(r"//([^:/]+)(?::(\d+))?/([^?]+)", url)
        if m:
            conf["host"] = m.group(1) or conf["host"]
            conf["port"] = int(m.group(2) or 3306)
            conf["database"] = m.group(3) or conf["database"]
        if props.get("jdbc.username"):
            conf["user"] = props["jdbc.username"]
        if props.get("jdbc.password"):
            conf["password"] = props["jdbc.password"]
    return conf


def clean_spaces(v):
    if v is None:
        return ""
    return re.sub(r"\s+", " ", str(v).replace("\x00", "")).strip()


def clean_text(v):
    if v is None:
        return ""
    return str(v).replace("\x00", "").replace("\r", "").strip()


def clip_chars(s, n):
    return s if len(s) <= n else s[:n]


def clip_bytes(s, n):
    b = s.encode("utf-8")
    if len(b) <= n:
        return s
    return b[:n].decode("utf-8", errors="ignore")


def normalize_paras(raw):
    if raw is None:
        return []
    if isinstance(raw, str):
        raw = [raw]
    out = []
    if isinstance(raw, list):
        for p in raw:
            if isinstance(p, str):
                t = clean_text(p)
                if t:
                    out.append(t)
            elif isinstance(p, dict):
                # 个别嵌套结构（例如蒙学）不在此处理
                continue
    return out


def content_hash(title, paras):
    body = re.sub(r"\s+", "", "\n".join(paras))
    raw = (clean_spaces(title) + "\x00" + body).encode("utf-8")
    return hashlib.md5(raw).hexdigest()


def split_lines(paras):
    """把段落切成 poem_line.line_text ≤ 200 字符的行。"""
    lines = []
    for p in paras:
        p = clean_text(p)
        if not p:
            continue
        while len(p) > 200:
            cut = max(p.rfind(ch, 0, 200) for ch in "。！？；")
            if cut >= 80:
                cut += 1
            else:
                cut = p.rfind("，", 0, 200)
                cut = cut + 1 if cut >= 80 else 200
            part = p[:cut].strip()
            if part:
                lines.append(part)
            p = p[cut:].strip()
        if p:
            lines.append(p)
    return lines


class Importer:

    def __init__(self, conn, root, limit=None):
        self.conn = conn
        self.root = root
        self.limit = limit
        self.cur = conn.cursor()
        self.dynasty_ids = {}
        self.genre_ids = {}
        self.author_ids = {}
        self.bio_done = set()
        self.seen = set()
        self.batch = []
        self.inserted = 0
        self.skipped_dup = 0
        self.skipped_empty = 0
        self.processed = 0
        self.poem_next_id = 1

        self.cur.execute("SELECT id, name, sort_no FROM dynasty")
        for row in self.cur.fetchall():
            self.dynasty_ids[row[1]] = row[0]
        self.cur.execute("SELECT id, name FROM genre")
        for row in self.cur.fetchall():
            self.genre_ids[row[1]] = row[0]
        self.cur.execute("SELECT id, name, dynasty_id FROM author")
        for row in self.cur.fetchall():
            self.author_ids[(row[2], row[1])] = row[0]

        # 已有诗文参与去重
        self.cur.execute("SELECT title, content FROM poem")
        for title, content in self.cur.fetchall():
            paras = [p for p in (content or "").split("\n")]
            self.seen.add(content_hash(title or "", paras))

        self.cur.execute(
            "SELECT AUTO_INCREMENT FROM information_schema.TABLES "
            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'poem'"
        )
        row = self.cur.fetchone()
        self.poem_next_id = int(row[0]) if row and row[0] else 1
        self.bios = self.load_bios()
        self.ensure_dicts()

    def load_bios(self):
        bios = {}
        root = self.root
        for rel, dyn in (("全唐诗/authors.tang.json", "隋唐"),
                         ("全唐诗/authors.song.json", "宋")):
            fp = os.path.join(root, rel)
            if not os.path.exists(fp):
                continue
            try:
                with open(fp, encoding="utf-8") as f:
                    data = json.load(f)
            except Exception:
                continue
            for item in data or []:
                if not isinstance(item, dict):
                    continue
                name = clean_spaces(item.get("name"))
                desc = clean_text(item.get("desc"))
                if name and desc:
                    bios[(dyn, clip_chars(name, 50))] = clip_bytes(desc, 60000)
        return bios

    def ensure_dicts(self):
        dynasty_sort = {
            "先秦": 1, "汉魏": 2, "南北朝": 3, "隋唐": 4, "五代": 5,
            "宋": 6, "元": 7, "明": 8, "清": 9,
        }
        genre_sort = {
            "诗经": 1, "楚辞": 2, "乐府": 3, "五言诗": 4,
            "诗": 5, "词": 6, "曲": 7, "文": 8,
        }
        for name, sort_no in dynasty_sort.items():
            if name in self.dynasty_ids:
                self.cur.execute("UPDATE dynasty SET sort_no=%s WHERE id=%s", (sort_no, self.dynasty_ids[name]))
            else:
                self.cur.execute("INSERT INTO dynasty (name, sort_no) VALUES (%s, %s)", (name, sort_no))
                self.dynasty_ids[name] = self.cur.lastrowid
        for name, sort_no in genre_sort.items():
            if name in self.genre_ids:
                self.cur.execute("UPDATE genre SET sort_no=%s WHERE id=%s", (sort_no, self.genre_ids[name]))
            else:
                self.cur.execute("INSERT INTO genre (name, sort_no) VALUES (%s, %s)", (name, sort_no))
                self.genre_ids[name] = self.cur.lastrowid
        self.conn.commit()

    def ensure_author(self, dynasty_name, name, bio=None):
        dynasty_id = self.dynasty_ids[dynasty_name]
        name = clip_chars(clean_spaces(name) or "佚名", 50)
        key = (dynasty_id, name)
        if key in self.author_ids:
            aid = self.author_ids[key]
            if bio and key not in self.bio_done:
                self.cur.execute(
                    "UPDATE author SET intro=COALESCE(NULLIF(intro,''), %s) WHERE id=%s",
                    (clip_bytes(bio, 60000), aid),
                )
                self.bio_done.add(key)
            return aid
        intro = bio or self.bios.get((dynasty_name, name))
        if intro:
            intro = clip_bytes(clean_text(intro), 60000)
        self.cur.execute(
            "INSERT INTO author (name, dynasty_id, intro) VALUES (%s, %s, %s)",
            (name, dynasty_id, intro),
        )
        aid = self.cur.lastrowid
        self.author_ids[key] = aid
        if intro:
            self.bio_done.add(key)
        return aid

    def add(self, source, dynasty_name, genre_name, author, title, paras, appreciation=None, bio=None):
        self.processed += 1
        if self.limit and self.inserted >= self.limit:
            return
        paras = [clean_text(p) for p in paras if clean_text(p)]
        if not paras:
            self.skipped_empty += 1
            return
        title = clip_chars(clean_spaces(title) or "无题", 100)
        author = clean_spaces(author) or "佚名"
        h = content_hash(title, paras)
        if h in self.seen:
            self.skipped_dup += 1
            return
        self.seen.add(h)

        dynasty_id = self.dynasty_ids[dynasty_name]
        genre_id = self.genre_ids[genre_name]
        author_id = self.ensure_author(dynasty_name, author, bio)
        content = clip_bytes("\n".join(paras), 60000)
        famous = clip_chars(paras[0], 200)
        appreciation = clip_bytes(clean_text(appreciation), 60000) if appreciation else None
        search = clip_chars(" ".join([title, author, dynasty_name, genre_name, source, famous]), 500)
        lines = split_lines(paras)
        if not lines:
            lines = [famous]

        row = (
            title, author_id, dynasty_id, genre_id, content, appreciation,
            famous, None, None, 0, 1, search,
        )
        self.batch.append((row, lines))
        if len(self.batch) >= 500:
            self.flush()

    def flush(self):
        if not self.batch:
            return
        poem_sql = (
            "INSERT INTO poem (title, author_id, dynasty_id, genre_id, content, appreciation, "
            "famous_line, grade_stage, difficulty, view_count, status, search_text) "
            "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)"
        )
        self.cur.executemany(poem_sql, [p[0] for p in self.batch])
        base_id = self.poem_next_id
        line_rows = []
        for i, (_, lines) in enumerate(self.batch):
            pid = base_id + i
            for no, text in enumerate(lines, 1):
                line_rows.append((pid, no, clip_chars(text, 200)))
        line_sql = "INSERT INTO poem_line (poem_id, line_no, line_text) VALUES (%s,%s,%s)"
        for i in range(0, len(line_rows), 5000):
            self.cur.executemany(line_sql, line_rows[i:i + 5000])
        self.poem_next_id += len(self.batch)
        self.inserted += len(self.batch)
        self.batch.clear()
        self.conn.commit()

    def finish(self):
        self.flush()
        self.cur.close()
        # 同步更新 AUTO_INCREMENT 到实际最大 ID + 1（避免显式 ID 造成偏差）
        c = self.conn.cursor()
        c.execute("SELECT COALESCE(MAX(id), 0) + 1 FROM poem")
        nxt = c.fetchone()[0]
        c.execute("ALTER TABLE poem AUTO_INCREMENT = %s" % int(nxt))
        self.conn.commit()
        c.close()


def iter_records(root):
    """按数据集产出 (source, dynasty, genre, author, title, paragraphs, appreciation, bio)。"""
    # 1) 全唐诗 / 全宋诗
    for prefix, dynasty in (("poet.tang", "隋唐"), ("poet.song", "宋")):
        for fp in sorted(glob.glob(os.path.join(root, "全唐诗", prefix + ".*.json"))):
            yield from _load_standard(fp, "全唐诗", dynasty, "诗", title_key="title")

    # 2) 全唐诗补充/选本
    yield from _load_standard(os.path.join(root, "全唐诗", "唐诗三百首.json"), "全唐诗·唐诗三百首", "隋唐", "诗", title_key="title")
    yield from _load_standard(os.path.join(root, "全唐诗", "唐诗补录.json"), "全唐诗·补录", "隋唐", "诗", title_key="title")

    # 3) 宋词
    for fp in sorted(glob.glob(os.path.join(root, "宋词", "ci.song.*.json"))):
        yield from _load_standard(fp, "宋词", "宋", "词", title_key="rhythmic")

    # 4) 元曲
    yield from _load_standard(os.path.join(root, "元曲", "yuanqu.json"), "元曲", "元", "曲", title_key="title")

    # 5) 五代诗词（花间集、南唐）
    for fp in sorted(glob.glob(os.path.join(root, "五代诗词", "**", "*.json"), recursive=True)):
        if os.path.basename(fp).lower() == "readme.md":
            continue
        yield from _load_standard(fp, "五代诗词", "五代", "词", title_key="title")

    # 6) 诗经
    fp = os.path.join(root, "诗经", "shijing.json")
    for item in _read_list(fp):
        paras = normalize_paras(item.get("content"))
        chapter = clean_spaces(item.get("chapter"))
        section = clean_spaces(item.get("section"))
        source = "诗经" + (("·" + chapter) if chapter else "") + (("·" + section) if section else "")
        yield (source, "先秦", "诗经", "佚名", clean_spaces(item.get("title")), paras, None, None)

    # 7) 楚辞
    fp = os.path.join(root, "楚辞", "chuci.json")
    for item in _read_list(fp):
        paras = normalize_paras(item.get("content"))
        section = clean_spaces(item.get("section"))
        source = "楚辞" + (("·" + section) if section else "")
        yield (source, "先秦", "楚辞", clean_spaces(item.get("author")) or "佚名",
               clean_spaces(item.get("title")), paras, None, None)

    # 8) 曹操诗集
    fp = os.path.join(root, "曹操诗集", "caocao.json")
    for item in _read_list(fp):
        yield ("曹操诗集", "汉魏", "乐府", "曹操", clean_spaces(item.get("title")),
               normalize_paras(item.get("paragraphs")), None, None)

    # 9) 纳兰性德
    fp = os.path.join(root, "纳兰性德", "纳兰性德诗集.json")
    for item in _read_list(fp):
        yield ("纳兰性德", "清", "词", clean_spaces(item.get("author")) or "纳兰性德",
               clean_spaces(item.get("title")), normalize_paras(item.get("para")), None, None)

    # 10) 水墨唐诗
    fp = os.path.join(root, "水墨唐诗", "shuimotangshi.json")
    for item in _read_list(fp):
        yield ("水墨唐诗", "隋唐", "诗", clean_spaces(item.get("author")), clean_spaces(item.get("title")),
               normalize_paras(item.get("paragraphs")), clean_text(item.get("prologue")), None)

    # 11) 御定全唐詩
    for fp in sorted(glob.glob(os.path.join(root, "御定全唐詩", "json", "*.json"))):
        for item in _read_list(fp):
            yield ("御定全唐詩", "隋唐", "诗", clean_spaces(item.get("author")), clean_spaces(item.get("title")),
                   normalize_paras(item.get("paragraphs")), None, clean_text(item.get("biography")))


def _read_list(fp):
    if not os.path.exists(fp):
        return []
    try:
        with open(fp, encoding="utf-8") as f:
            data = json.load(f)
    except Exception as e:
        print(f"[WARN] 读取失败 {fp}: {e}")
        return []
    if isinstance(data, dict):
        data = [data]
    return [x for x in data if isinstance(x, dict)] if isinstance(data, list) else []


def _load_standard(fp, source, dynasty, genre, title_key="title"):
    for item in _read_list(fp):
        title = clean_spaces(item.get(title_key)) or clean_spaces(item.get("title"))
        author = clean_spaces(item.get("author")) or "佚名"
        paras = normalize_paras(item.get("paragraphs") or item.get("para") or item.get("content"))
        yield (source, dynasty, genre, author, title, paras, None, None)


def main():
    root = str(DEFAULT_ROOT)
    limit = None
    args = sys.argv[1:]
    i = 0
    while i < len(args):
        if args[i] == "--limit" and i + 1 < len(args):
            limit = int(args[i + 1])
            i += 2
        else:
            root = args[i]
            i += 1
    if not os.path.isdir(root):
        print("找不到数据目录:", root)
        sys.exit(1)
    print("数据目录:", root)
    conf = load_db_conf()
    conn = pymysql.connect(**conf)
    imp = Importer(conn, root, limit)
    try:
        for rec in iter_records(root):
            source, dynasty, genre, author, title, paras, appreciation, bio = rec
            imp.add(source, dynasty, genre, author, title, paras, appreciation, bio)
            if imp.processed % 20000 == 0:
                print(f"  已扫描 {imp.processed} 条，已入库 {imp.inserted} 条，跳过重复 {imp.skipped_dup} 条", flush=True)
            if limit and imp.inserted >= limit:
                break
        imp.finish()
        conn.commit()
        print("=== 导入完成 ===")
        print(f"扫描记录: {imp.processed}, 新增诗文: {imp.inserted}, 重复跳过: {imp.skipped_dup}, 空内容跳过: {imp.skipped_empty}")
        cur = conn.cursor()
        cur.execute("SELECT COUNT(*) FROM poem")
        print("poem 总数:", cur.fetchone()[0])
        cur.execute("SELECT COUNT(*) FROM poem_line")
        print("poem_line 总数:", cur.fetchone()[0])
        cur.execute("SELECT COUNT(*) FROM author")
        print("author 总数:", cur.fetchone()[0])
        cur.execute(
            "SELECT d.name, COUNT(*) FROM poem p JOIN dynasty d ON p.dynasty_id=d.id "
            "GROUP BY d.name ORDER BY d.id"
        )
        print("按朝代:", cur.fetchall())
        cur.execute(
            "SELECT g.name, COUNT(*) FROM poem p LEFT JOIN genre g ON p.genre_id=g.id "
            "GROUP BY g.name ORDER BY g.id"
        )
        print("按体裁:", cur.fetchall())
        cur.close()
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


if __name__ == "__main__":
    main()
