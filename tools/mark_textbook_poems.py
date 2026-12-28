# -*- coding: utf-8 -*-
"""
将统编版（部编版）小学、初中、高中语文课本中的古诗词写入诗词库并标记为课内：
- 读取 tools/textbook_catalog.json（229 首，按课本册次与顺序）
- 读取 tools/textbook_poems_extra.json（库中缺失诗词的原文、少量整篇覆盖）
- 优先复用诗词库中已有记录；已有记录会校正为教材标题、教材册次、学段与简化字原文
- 库中没有的诗词新建记录，归入对应朝代、作者、体裁
- 可重复执行（按册次+标题定位，不会重复插入）

用法：
    python mark_textbook_poems.py [--dry-run]
"""
import argparse
import json
import re
import sys
from pathlib import Path

import opencc
import pymysql

BASE_DIR = Path(__file__).resolve().parents[1]  # gsw/
PROPS = BASE_DIR / "src" / "db.properties"
CATALOG = Path(__file__).resolve().parent / "textbook_catalog.json"
EXTRA = Path(__file__).resolve().parent / "textbook_poems_extra.json"
AUTHOR_INTROS = Path(__file__).resolve().parent / "textbook_author_intros.json"

EDITION = "部编版"
T2S = opencc.OpenCC("t2s")

# 经过逐条核对的库内记录 id（同名多篇、异体字标题、原始演示数据等）
ID_BY_TITLE = {
    # 小学
    "咏鹅": 347768,
    "悯农（其二）": 344477,
    "悯农（其一）": 344471,
    "静夜思": 350589,
    "望庐山瀑布": 55982,
    "敕勒歌": 14,
    "雪梅": 228175,
    "清平乐·村居": 314415,
    "塞下曲": 6873,
    "西江月·夜行黄沙道中": 314482,
    "游园不值": 161499,
    "迢迢牵牛星": 5,
    "长歌行": 6,
    "采薇（节选）": 3,
    "卜算子·送鲍浩然之浙东": 312590,
    "浣溪沙": 312885,
    # 初中
    "观沧海": 9,
    "次北固山下": 344423,
    "闻王昌龄左迁龙标遥有此寄": 55701,
    "天净沙·秋思": 339618,
    "峨眉山月歌": 55550,
    "行军九日思长安故园": 344397,
    "夜上受降城闻笛": 344349,
    "秋词（其一）": 11379,
    "夜雨寄北": 22333,
    "木兰诗": 13,
    "竹里馆": 344440,
    "春夜洛城闻笛": 56185,
    "逢入京使": 344392,
    "晚春": 10199,
    "登幽州台歌": 344455,
    "望岳": 344419,
    "登飞来峰": 238335,
    "游山西村": 89920,
    "泊秦淮": 344506,
    "贾生": 22689,
    "过松源晨炊漆公店（其五）": 106438,
    "约客": 152778,
    "野望": 346499,
    "黄鹤楼": 344422,
    "使至塞上": 53368,
    "渡荆门送别": 55767,
    "钱塘湖春行": 16261,
    "龟虽寿": 10,
    "春望": 3067,
    "雁门太守行": 13833,
    "赤壁": 344502,
    "渔家傲（天接云涛连晓雾）": 328934,
    "浣溪沙（一曲新词酒一杯）": 311650,
    "采桑子（轻舟短棹西湖好）": 311813,
    "相见欢（金陵城上西楼）": 328079,
    "如梦令（常记溪亭日暮）": 328935,
    "关雎": 1,
    "蒹葭": 2,
    "送杜少府之任蜀州": 23476,
    "望洞庭湖赠张丞相": 55075,
    "题破山寺后禅院": 54279,
    "送友人": 55841,
    "卜算子·黄州定慧院寓居作": 312770,
    "卜算子·咏梅": 332092,
    "行路难（其一）": 55346,
    "酬乐天扬州初逢席上见赠": 11144,
    "水调歌头（明月几时有）": 312674,
    "月夜忆舍弟": 3146,
    "长沙过贾谊宅": 54785,
    "左迁至蓝关示侄孙湘": 10254,
    "商山早行": 26293,
    "咸阳城东楼": 22003,
    "无题": 22441,
    "丑奴儿·书博山道中壁": 314599,
    "渔家傲·秋思": 311257,
    "江城子·密州出猎": 312788,
    "破阵子·为陈同甫赋壮词以寄之": 314717,
    "十五从军征": 7,
    "南乡子·登京口北固亭有怀": 325577,
    "过零丁洋": 213519,
    "定风波（莫听穿林打叶声）": 312724,
    "临江仙·夜登小阁，忆洛中旧游": 329471,
    "太常引·建康中秋夜为吕叔潜赋": 314651,
    "浣溪沙（身向云山那畔行）": 344255,
    "南安军": 213541,
    # 高中
    "短歌行": 11,
    "梦游天姥吟留别": 55743,
    "登高": 344406,
    "琵琶行并序": 15518,
    "念奴娇·赤壁怀古": 312682,
    "永遇乐·京口北固亭怀古": 325537,
    "声声慢（寻寻觅觅）": 328967,
    "文氏外孙入村收麦": 255615,
    "静女": 343728,
    "虞美人": 343646,
    "鹊桥仙（纤云弄巧）": 326009,
    "登岳阳楼": 344418,
    "桂枝香·金陵怀古": 312246,
    "念奴娇·过洞庭": 313554,
    "无衣": 343819,
    "春江花月夜": 45534,
    "将进酒": 55341,
    "江城子·乙卯正月二十日夜记梦": 312793,
    "燕歌行并序": 2446,
    "李凭箜篌引": 13817,
    "锦瑟": 344437,
    "书愤": 91994,
    "离骚（节选）": 4,
    "孔雀东南飞并序": 12,
    "蜀道难": 55336,
    "蜀相": 3191,
    "望海潮（东南形胜）": 311399,
    "扬州慢（淮左名都）": 315912,
    "客至": 344410,
    "登快阁": 264246,
    "临安春雨初霁": 91997,
}

SHIJING_TITLES = {"关雎", "蒹葭", "式微", "子衿", "芣苢", "采薇（节选）", "无衣", "静女", "氓"}
CI_PREFIXES = ("清平乐", "西江月", "卜算子", "浣溪沙", "采桑子", "相见欢", "如梦令", "渔家傲",
               "江城子", "破阵子", "南乡子", "满江红", "水调歌头", "定风波", "临江仙", "太常引",
               "丑奴儿", "行香子", "望海潮", "扬州慢", "念奴娇", "永遇乐", "声声慢", "鹊桥仙",
               "虞美人", "桂枝香", "青玉案", "蝶恋花", "诉衷情", "酒泉子", "生查子")
QU_PREFIXES = ("天净沙", "山坡羊", "朝天子", "四块玉", "水仙子", "折桂令")
YUE_FU_TITLES = {"江南", "木兰诗", "敕勒歌", "十五从军征", "长歌行", "孔雀东南飞并序", "梁甫行"}


def load_db_conf():
    conf = {"host": "localhost", "port": 3306, "user": "root", "password": "",
            "database": "gsw_db", "charset": "utf8mb4", "autocommit": False}
    if PROPS.exists():
        props = {}
        for line in PROPS.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            props[k.strip()] = v.strip()
        m = re.search(r"//([^:/]+)(?::(\d+))?/([^?]+)", props.get("jdbc.url", ""))
        if m:
            conf["host"] = m.group(1) or conf["host"]
            conf["port"] = int(m.group(2) or 3306)
            conf["database"] = m.group(3) or conf["database"]
        conf["user"] = props.get("jdbc.username", conf["user"])
        conf["password"] = props.get("jdbc.password", conf["password"])
    return conf


def s2s(s):
    return T2S.convert(s or "")


def norm(s):
    return re.sub(r"[^\u4e00-\u9fff]", "", s2s(s))


def core_title(t):
    t = norm(t)
    t = re.sub(r"(并序|节选)", "", t)
    t = re.sub(r"(其[一二三四五六七八九十百]+|之[一二三四五六七八九十]+)$", "", t)
    return t


def clip(s, n):
    s = s or ""
    return s if len(s) <= n else s[:n]


def infer_genre_id(title, author, genre_map):
    if title in SHIJING_TITLES:
        name = "诗经"
    elif title.startswith("离骚"):
        name = "楚辞"
    elif title.startswith(QU_PREFIXES):
        name = "曲"
    elif title.startswith(CI_PREFIXES):
        name = "词"
    elif title in YUE_FU_TITLES:
        name = "乐府"
    elif title in {"庭中有奇树", "涉江采芙蓉", "饮酒（其五）", "归园田居（其一）", "迢迢牵牛星", "赠从弟（其二）"}:
        name = "五言诗"
    else:
        name = "诗"
    return genre_map.get(name)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dry-run", action="store_true", help="只校验并打印结果，回滚数据库修改")
    args = parser.parse_args()

    catalog = json.loads(CATALOG.read_text(encoding="utf-8"))
    extra = json.loads(EXTRA.read_text(encoding="utf-8"))
    missing_contents = extra.get("missing_contents", {})
    overrides = extra.get("content_overrides", {})

    conn = pymysql.connect(**load_db_conf())
    cur = conn.cursor()
    cur.execute("SELECT id, name FROM dynasty")
    dynasty_map = {norm(n): i for i, n in cur.fetchall()}
    cur.execute("SELECT id, name FROM genre")
    genre_map = {norm(n): i for i, n in cur.fetchall()}
    cur.execute("SELECT id, name FROM author")
    author_rows = cur.fetchall()
    author_by_name = {}
    for aid, name in author_rows:
        author_by_name.setdefault(norm(name), []).append(aid)

    poem_rows_cache = {}
    author_poems_cache = {}

    def get_poem(pid):
        if pid not in poem_rows_cache:
            cur.execute("SELECT id, title, content, author_id, dynasty_id, genre_id, famous_line, difficulty, grade_stage "
                        "FROM poem WHERE id=%s", (pid,))
            poem_rows_cache[pid] = cur.fetchone()
        return poem_rows_cache[pid]

    def poems_for_aids(aids):
        key = tuple(sorted(aids))
        if key not in author_poems_cache:
            rows = []
            if aids:
                cur.execute("SELECT p.id, p.title, p.content, a.name, d.name FROM poem p "
                            "JOIN author a ON p.author_id=a.id JOIN dynasty d ON p.dynasty_id=d.id "
                            "WHERE p.author_id IN (%s)" % ",".join(["%s"] * len(aids)), list(aids))
                rows = cur.fetchall()
            author_poems_cache[key] = rows
        return author_poems_cache[key]

    def find_candidate(item, volume):
        if item["title"] in ID_BY_TITLE:
            row = get_poem(ID_BY_TITLE[item["title"]])
            if row:
                return row[0]
        author = item["author"]
        dyn = "隋唐" if item["dynasty"] == "唐" else item["dynasty"]
        if author == "佚名":
            did = dynasty_map.get(norm(dyn))
            if not did:
                return None
            cur.execute("SELECT p.id, p.title, p.content, a.name, d.name FROM poem p "
                        "JOIN author a ON p.author_id=a.id JOIN dynasty d ON p.dynasty_id=d.id "
                        "WHERE p.dynasty_id=%s", (did,))
            rows = cur.fetchall()
        else:
            rows = poems_for_aids(author_by_name.get(norm(author), []))
        tf = core_title(item["title"])
        tc = norm(item.get("content", ""))
        best = None
        for r in rows:
            pid, title, content, au, dn = r
            if pid in used_ids:
                continue
            rt = core_title(title)
            if not tf or not rt:
                continue
            exact = tf == rt
            contains = (tf in rt or rt in tf) and min(len(tf), len(rt)) >= 3
            sim = 0.0
            if tc:
                import difflib
                sim = difflib.SequenceMatcher(None, tc, norm(content)).ratio()
            if tc:
                if sim < 0.55 and not (exact and sim >= 0.35):
                    continue
            else:
                if not (exact or contains):
                    continue
            score = (3 if exact else 2 if contains else 0) + (2 * sim if tc else 0)
            if best is None or score > best[0]:
                best = (score, pid)
        return best[1] if best else None

    inserted, updated, skipped = [], [], []
    used_ids = {}
    for book in catalog["books"]:
        stage, volume = book["stage"], book["volume"]
        for idx, item in enumerate(book["items"], start=1):
            title = item["title"]
            author = item["author"]
            dyn_name = "隋唐" if item["dynasty"] == "唐" else item["dynasty"]
            override_key = "%s|%s" % (volume, title)
            stage_key = "%s|%s" % (stage, title)
            content_override = overrides.get(override_key) or overrides.get(stage_key)

            pid = find_candidate(item, volume)
            if pid and pid in used_ids:
                raise ValueError("《%s》与《%s》匹配到同一条诗文 id=%s" % (title, used_ids[pid], pid))

            if pid:
                row = get_poem(pid)
                old_title, old_content, old_author_id, old_dynasty_id, old_genre_id, old_famous, old_diff, old_stage = row[1:]
                # 计算最终原文
                if content_override:
                    content = content_override
                elif item.get("content"):
                    content = item["content"]
                else:
                    content = s2s(old_content)
                if not content or not content.strip():
                    raise ValueError("《%s》原文为空" % title)
                if old_famous and old_famous.strip():
                    famous_line = old_famous
                else:
                    fl = [x for x in content.splitlines() if x.strip()]
                    famous_line = clip(" ".join(fl[:2]), 200)
                difficulty = old_diff if old_diff else ("入门" if stage == "小学" else ("基础" if stage == "初中" else "进阶"))
                search_text = clip(" ".join([title, author, dyn_name, volume, famous_line, content[:180]]), 500)
                cur.execute(
                    "UPDATE poem SET title=%s, content=%s, famous_line=%s, grade_stage=%s, "
                    "textbook_edition=%s, textbook_volume=%s, order_no=%s, unit_no=NULL, "
                    "difficulty=%s, search_text=%s, status=1 WHERE id=%s",
                    (title, content, famous_line, stage, EDITION, volume, idx,
                     difficulty, search_text, pid),
                )
                used_ids[pid] = title
                updated.append((pid, stage, volume, title, "原有" if not content_override else "原文覆盖"))
            else:
                # 新建缺失篇目
                content = content_override or missing_contents.get(override_key)
                if not content:
                    raise ValueError("《%s》（%s）在库中未找到且未提供原文" % (title, volume))
                did = dynasty_map.get(norm(dyn_name))
                if not did:
                    raise ValueError("未知朝代：%s（%s）" % (dyn_name, title))
                if author == "佚名":
                    cur.execute("SELECT id FROM author WHERE name=%s AND dynasty_id=%s", (author, did))
                    ar = cur.fetchone()
                    if ar:
                        aid = ar[0]
                    else:
                        cur.execute("INSERT INTO author(name,dynasty_id) VALUES(%s,%s)", (author, did))
                        aid = cur.lastrowid
                else:
                    aids = author_by_name.get(norm(author), [])
                    if aids:
                        aid = aids[0]
                    else:
                        cur.execute("INSERT INTO author(name,dynasty_id) VALUES(%s,%s)", (author, did))
                        aid = cur.lastrowid
                        author_by_name.setdefault(norm(author), []).append(aid)
                gid = infer_genre_id(title, author, genre_map)
                fl = [x for x in content.splitlines() if x.strip()]
                famous_line = clip(" ".join(fl[:2]), 200)
                difficulty = "入门" if stage == "小学" else ("基础" if stage == "初中" else "进阶")
                search_text = clip(" ".join([title, author, dyn_name, volume, famous_line, content[:180]]), 500)
                cur.execute(
                    "INSERT INTO poem(title,author_id,dynasty_id,genre_id,content,famous_line,grade_stage,"
                    "textbook_edition,textbook_volume,order_no,difficulty,status,search_text) "
                    "VALUES(%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,1,%s)",
                    (title, aid, did, gid, content, famous_line, stage, EDITION, volume, idx, difficulty, search_text),
                )
                new_id = cur.lastrowid
                used_ids[new_id] = title
                inserted.append((new_id, stage, volume, title))

    # 补齐课内诗文作者的简介（已有简介不覆盖）
    if AUTHOR_INTROS.exists():
        intros = json.loads(AUTHOR_INTROS.read_text(encoding="utf-8"))
        cur.execute("SELECT DISTINCT a.id, a.name FROM author a JOIN poem p ON p.author_id=a.id "
                    "WHERE p.textbook_edition=%s AND (a.intro IS NULL OR a.intro='')", (EDITION,))
        for aid, name in cur.fetchall():
            if name in intros:
                cur.execute("UPDATE author SET intro=%s WHERE id=%s", (intros[name], aid))

    if args.dry_run:
        conn.rollback()
    else:
        conn.commit()
    conn.close()

    print("共处理 %d 首：复用/更新 %d 首，新增 %d 首。" %
          (sum(len(b["items"]) for b in catalog["books"]), len(updated), len(inserted)))
    by_book = {}
    for _, stage, volume, title, _ in updated:
        by_book[(stage, volume)] = by_book.get((stage, volume), 0) + 1
    for _, stage, volume, title in inserted:
        by_book[(stage, volume)] = by_book.get((stage, volume), 0) + 1
    for (stage, volume), cnt in by_book.items():
        print("  %s %s：%d 首" % (stage, volume, cnt))
    if inserted:
        print("新增篇目：")
        for _, stage, volume, title in inserted:
            print("  + [%s/%s] %s" % (stage, volume, title))
    if args.dry_run:
        print("dry-run：已回滚，未修改数据库。")


if __name__ == "__main__":
    main()
