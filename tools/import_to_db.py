# -*- coding: utf-8 -*-
"""
把 parse_poetry.py 产出的统一 JSON 灌进 gsw_db
用法：
    python import_to_db.py out/poems.json
"""
import json, sys, os
import pymysql   # 若未装: pip install pymysql

DB_CONF = {
    "host": "localhost", "port": 3306,
    "user": "root", "password": "your_password_here",
    "database": "gsw_db", "charset": "utf8mb4",
}

def ensure_dynasty(conn, name):
    cur = conn.cursor()
    cur.execute("SELECT id FROM dynasty WHERE name=%s", (name,))
    r = cur.fetchone()
    if r: return r[0]
    cur.execute("INSERT INTO dynasty (name, sort_no) VALUES (%s, %s)", (name, 0))
    return cur.lastrowid

def ensure_genre(conn, name):
    cur = conn.cursor()
    cur.execute("SELECT id FROM genre WHERE name=%s", (name,))
    r = cur.fetchone()
    if r: return r[0]
    cur.execute("INSERT INTO genre (name, sort_no) VALUES (%s, %s)", (name, 0))
    return cur.lastrowid

def ensure_author(conn, name, dynasty_id):
    cur = conn.cursor()
    cur.execute("SELECT id FROM author WHERE name=%s AND dynasty_id=%s", (name, dynasty_id))
    r = cur.fetchone()
    if r: return r[0]
    cur.execute("INSERT INTO author (name, dynasty_id) VALUES (%s, %s)", (name, dynasty_id))
    return cur.lastrowid

def import_poem(conn, poem):
    dynasty_id = ensure_dynasty(conn, poem["dynasty_hint"])
    genre_id   = ensure_genre(conn, poem["genre_hint"])
    author_id  = ensure_author(conn, poem["author"], dynasty_id)

    content = "\n".join(l["text"] for l in poem["lines"])
    famous  = poem["lines"][0]["text"] if poem["lines"] else ""
    search  = f"{poem['title']} {poem['author']} {famous}"

    cur = conn.cursor()
    # 跳过重复（同标题同作者）
    cur.execute("SELECT id FROM poem WHERE title=%s AND author_id=%s", (poem["title"], author_id))
    if cur.fetchone():
        return None

    cur.execute("""
        INSERT INTO poem (title, author_id, dynasty_id, genre_id, content, famous_line, search_text, grade_stage)
        VALUES (%s,%s,%s,%s,%s,%s,%s,%s)
    """, (poem["title"], author_id, dynasty_id, genre_id, content, famous, search, "成人"))
    poem_id = cur.lastrowid

    # 分句入库
    for line in poem["lines"]:
        cur.execute("""
            INSERT INTO poem_line (poem_id, line_no, line_text)
            VALUES (%s, %s, %s)
        """, (poem_id, line["line_no"], line["text"]))
    return poem_id

def main():
    if len(sys.argv) < 2:
        print(__doc__); sys.exit(1)
    with open(sys.argv[1], encoding="utf-8") as f:
        poems = json.load(f)

    import pymysql
    conn = pymysql.connect(**DB_CONF)
    ok, skip = 0, 0
    try:
        for p in poems:
            try:
                pid = import_poem(conn, p)
                if pid: ok += 1
                else: skip += 1
            except Exception as e:
                print(f"[跳过] {p['title']}: {e}")
        conn.commit()
    finally:
        conn.close()
    print(f"\n完成: 新增 {ok} 首, 跳过重复 {skip} 首")

if __name__ == "__main__":
    main()
