# -*- coding: utf-8 -*-
"""
根据网络爬取整理后的 required_poems_enrichment.json，完善 9 篇课内必学诗文的：
原文与逐句注释/译文、全篇译文、赏析、历史背景与文学常识、作者介绍、主题/常识标签、课后练习。

用法：
    python enrich_required_poems.py [--dry-run]

说明：
- 可重复执行；poem_line 按 poem_id 重建；
- 课后练习优先原地更新已有题目，保留 question.id，避免已有答题记录被级联删除；
- 仅操作 JSON 中列出的 9 篇课内诗文（id 1,2,4,6,7,9,10,13,14），不影响其余 37 万余篇。
"""
import argparse
import json
import re
import sys
from pathlib import Path

import pymysql

BASE_DIR = Path(__file__).resolve().parents[1]  # gsw/
PROPS = BASE_DIR / "src" / "db.properties"
DATA_FILE = Path(__file__).resolve().parent / "required_poems_enrichment.json"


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


def clip(s, n):
    return s if len(s) <= n else s[:n]


def build_search_text(title, author, dynasty, famous_line, tags, appreciation):
    parts = [title, author, dynasty, famous_line, " ".join(tags), appreciation[:180]]
    return clip(" ".join(p for p in parts if p), 500)


def sync_questions(cur, poem_id, questions):
    """题目数量一致时原地更新（保留 question.id 与答题记录），否则重建。"""
    cur.execute("SELECT id FROM question WHERE poem_id=%s ORDER BY sort_no ASC, id ASC", (poem_id,))
    existing = [r[0] for r in cur.fetchall()]

    def update_one(qid, q, idx):
        qtype = q["type"]
        answer = q["answer"]
        options = q.get("options") or []
        if qtype == "SINGLE":
            labels = [o[0] for o in options]
            if answer not in labels:
                raise ValueError("题目答案 %s 不在选项中：%s" % (answer, q["stem"]))
        cur.execute(
            "UPDATE question SET type=%s, stem=%s, answer=%s, analysis=%s, "
            "difficulty=%s, sort_no=%s, status=1, course_id=NULL, exam_tag_id=NULL WHERE id=%s",
            (qtype, clip(q["stem"], 500), clip(answer, 500), q.get("analysis", ""),
             q.get("difficulty", "基础"), idx, qid),
        )
        cur.execute("DELETE FROM question_option WHERE question_id=%s", (qid,))
        if qtype == "SINGLE":
            for opt_idx, (label, content) in enumerate(options, start=1):
                cur.execute(
                    "INSERT INTO question_option(question_id,label,content,is_correct,sort_no) "
                    "VALUES(%s,%s,%s,%s,%s)",
                    (qid, label, clip(content, 300), 1 if label == answer else 0, opt_idx),
                )

    if len(existing) == len(questions):
        for idx, (qid, q) in enumerate(zip(existing, questions), start=1):
            update_one(qid, q, idx)
    else:
        if existing:
            cur.execute("DELETE FROM question WHERE poem_id=%s", (poem_id,))
        for idx, q in enumerate(questions, start=1):
            cur.execute(
                "INSERT INTO question(poem_id,course_id,type,stem,answer,analysis,exam_tag_id,"
                "difficulty,sort_no,status) VALUES(%s,NULL,%s,%s,%s,%s,NULL,%s,%s,1)",
                (poem_id, q["type"], clip(q["stem"], 500), clip(q["answer"], 500),
                 q.get("analysis", ""), q.get("difficulty", "基础"), idx),
            )
            qid = cur.lastrowid
            if q["type"] == "SINGLE":
                labels = [o[0] for o in q["options"]]
                if q["answer"] not in labels:
                    raise ValueError("题目答案 %s 不在选项中：%s" % (q["answer"], q["stem"]))
                for opt_idx, (label, content) in enumerate(q["options"], start=1):
                    cur.execute(
                        "INSERT INTO question_option(question_id,label,content,is_correct,sort_no) "
                        "VALUES(%s,%s,%s,%s,%s)",
                        (qid, label, clip(content, 300), 1 if label == q["answer"] else 0, opt_idx),
                    )
    return len(questions)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dry-run", action="store_true", help="只校验并打印计划，不提交数据库")
    args = parser.parse_args()

    data = json.loads(DATA_FILE.read_text(encoding="utf-8"))
    conn = pymysql.connect(**load_db_conf())
    touched_tags = set()
    try:
        with conn.cursor() as cur:
            for p in data["poems"]:
                pid = int(p["id"])
                cur.execute(
                    "SELECT p.id, p.title, a.name, d.name, a.id FROM poem p "
                    "JOIN author a ON p.author_id=a.id JOIN dynasty d ON p.dynasty_id=d.id "
                    "WHERE p.id=%s",
                    (pid,),
                )
                row = cur.fetchone()
                if not row:
                    raise ValueError("poem id=%s 不存在" % pid)
                db_title, author_name, dynasty_name, author_id = row[1], row[2], row[3], row[4]
                if db_title != p["title"]:
                    print("[警告] poem id=%s 库中标题为《%s》，JSON 标题为《%s》" % (pid, db_title, p["title"]))

                lines = p["lines"]
                if not lines:
                    raise ValueError("《%s》缺少逐句内容" % db_title)
                content = "\n".join(line["text"] for line in lines)
                translation = "\n".join(line["trans"] for line in lines)
                search_text = build_search_text(
                    db_title, author_name, dynasty_name, p["famous_line"], p["tags"], p["appreciation"]
                )

                cur.execute(
                    "UPDATE poem SET content=%s, translation=%s, appreciation=%s, background=%s, "
                    "famous_line=%s, difficulty=%s, search_text=%s WHERE id=%s",
                    (content, translation, p["appreciation"], p["background"],
                     p["famous_line"], p["difficulty"], search_text, pid),
                )

                cur.execute("DELETE FROM poem_line WHERE poem_id=%s", (pid,))
                cur.executemany(
                    "INSERT INTO poem_line(poem_id,line_no,line_text,note,trans) "
                    "VALUES(%s,%s,%s,%s,%s)",
                    [(pid, i, line["text"], line["note"], line["trans"])
                     for i, line in enumerate(lines, start=1)],
                )

                # 作者介绍（同一“朝代·作者”共享一行，按当前诗文关联的作者更新）
                key_dynasty, _, key_name = p["author_key"].partition("·")
                if key_dynasty != dynasty_name or key_name != author_name:
                    raise ValueError("《%s》作者键 %s 与库中 %s·%s 不一致" % (db_title, p["author_key"], dynasty_name, author_name))
                cur.execute(
                    "UPDATE author a JOIN poem p ON p.author_id=a.id JOIN dynasty d ON p.dynasty_id=d.id "
                    "SET a.intro=%s WHERE p.id=%s",
                    (data["authors"][p["author_key"]], pid),
                )

                # 标签：优先复用同名标签，否则新增为 EXAM 类文学常识/考点标签
                for tag_name in p["tags"]:
                    cur.execute("SELECT id FROM tag WHERE name=%s ORDER BY id ASC LIMIT 1", (tag_name,))
                    trow = cur.fetchone()
                    if trow:
                        tag_id = trow[0]
                    else:
                        cur.execute(
                            "INSERT INTO tag(name,category,use_count,status) VALUES(%s,'EXAM',0,1)",
                            (tag_name,),
                        )
                        tag_id = cur.lastrowid
                    cur.execute(
                        "INSERT IGNORE INTO poem_tag(poem_id,tag_id) VALUES(%s,%s)",
                        (pid, tag_id),
                    )
                    touched_tags.add(tag_id)

                qcount = sync_questions(cur, pid, p["questions"])
                print("已处理 poem_id=%s《%s》：%d 句，%d 题，%d 个标签" %
                      (pid, db_title, len(lines), qcount, len(p["tags"])))

            for tag_id in touched_tags:
                cur.execute(
                    "UPDATE tag SET use_count=(SELECT COUNT(*) FROM poem_tag WHERE tag_id=%s) WHERE id=%s",
                    (tag_id, tag_id),
                )

        if args.dry_run:
            conn.rollback()
            print("dry-run：已回滚，未修改数据库。")
        else:
            conn.commit()
            print("提交成功：已完善 %d 篇课内诗文。" % len(data["poems"]))
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


if __name__ == "__main__":
    main()
