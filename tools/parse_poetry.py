# -*- coding: utf-8 -*-
"""
chinese-poetry JSON 数据集 → 统一中间格式
用法：
    python parse_poetry.py <chinese-poetry解压目录> <输出json>
示例：
    python parse_poetry.py D:/dev/chinese-poetry-master out/poems.json
"""
import json, os, sys, glob, re
from pathlib import Path

# 支持的子集（唐以前）
SUBDIRS = {
    "shijing":    {"dynasty": "先秦", "default_genre": "诗经"},
    "chuci":      {"dynasty": "先秦", "default_genre": "楚辞"},
    "yuefu":      {"dynasty": "汉魏", "default_genre": "汉乐府"},
    "nanbeichao": {"dynasty": "南北朝", "default_genre": "南北朝乐府"},
    "wudai":      {"dynasty": "隋唐",  "default_genre": "五代词"},   # 五代偏唐，作为边界
}

def load_shijing(dir_path):
    """诗经: shijing.json 结构 [{title, chapter, section, content:[句]}, ...]"""
    out = []
    for fp in glob.glob(os.path.join(dir_path, "*.json")):
        with open(fp, encoding="utf-8") as f:
            data = json.load(f)
        for item in data:
            content_lines = item.get("content", [])
            out.append({
                "title": item.get("title", "").strip(),
                "author": "佚名",
                "dynasty_hint": "先秦",
                "genre_hint": "诗经",
                "chapter": item.get("chapter", ""),   # 国风/小雅/大雅/颂
                "section": item.get("section", ""),
                "lines": [{"line_no": i+1, "text": l.strip()} for i, l in enumerate(content_lines)],
                "raw": item,
            })
    return out

def load_chuci(dir_path):
    """楚辞: chuci/{九章, 九歌, 离骚...}.json，结构 [{title, chapter, content:[句]}]"""
    out = []
    for fp in glob.glob(os.path.join(dir_path, "**/*.json"), recursive=True):
        try:
            with open(fp, encoding="utf-8") as f:
                data = json.load(f)
        except:
            continue
        # 有些文件是 dict
        if isinstance(data, dict):
            data = [data]
        for item in data:
            if not isinstance(item, dict):
                continue
            content = item.get("content", [])
            # 楚辞的 content 有时是 [{"section":..., "lines":[...]}]
            lines = []
            idx = 1
            if content and isinstance(content[0], dict):
                for sec in content:
                    for l in sec.get("lines", []):
                        lines.append({"line_no": idx, "text": l.strip()})
                        idx += 1
            else:
                for l in content:
                    lines.append({"line_no": idx, "text": l.strip()})
                    idx += 1
            out.append({
                "title": item.get("title", "").strip() or Path(fp).stem,
                "author": item.get("author", "屈原"),
                "dynasty_hint": "先秦",
                "genre_hint": "楚辞",
                "chapter": item.get("chapter", ""),
                "lines": lines,
                "raw": item,
            })
    return out

def load_yuefu(dir_path):
    """汉乐府: yuefu.json [{title, author, content:[句]}]"""
    out = []
    for fp in glob.glob(os.path.join(dir_path, "*.json")):
        with open(fp, encoding="utf-8") as f:
            data = json.load(f)
        for item in data:
            content = item.get("content", [])
            out.append({
                "title": item.get("title", "").strip(),
                "author": item.get("author", "佚名").strip() or "佚名",
                "dynasty_hint": "汉魏",
                "genre_hint": "汉乐府",
                "lines": [{"line_no": i+1, "text": l.strip()} for i, l in enumerate(content)],
                "raw": item,
            })
    return out

def load_nanbeichao(dir_path):
    """南北朝: nanbeichao.json [{title, author, dynasty, content:[句]}]"""
    out = []
    for fp in glob.glob(os.path.join(dir_path, "*.json")):
        with open(fp, encoding="utf-8") as f:
            data = json.load(f)
        for item in data:
            content = item.get("content", [])
            out.append({
                "title": item.get("title", "").strip(),
                "author": item.get("author", "佚名").strip() or "佚名",
                "dynasty_hint": item.get("dynasty", "南北朝"),
                "genre_hint": "南北朝诗",
                "lines": [{"line_no": i+1, "text": l.strip()} for i, l in enumerate(content)],
                "raw": item,
            })
    return out

LOADERS = {
    "shijing":    load_shijing,
    "chuci":      load_chuci,
    "yuefu":      load_yuefu,
    "nanbeichao": load_nanbeichao,
}

def main():
    if len(sys.argv) < 3:
        print(__doc__); sys.exit(1)
    root = sys.argv[1]
    out_path = sys.argv[2]
    all_poems = []
    for sub, loader in LOADERS.items():
        # chinese-poetry 的 json 目录结构: json/shijing/shijing.json
        dir_path = os.path.join(root, "json", sub)
        if not os.path.isdir(dir_path):
            print(f"[跳过] 目录不存在: {dir_path}")
            continue
        poems = loader(dir_path)
        print(f"[OK] {sub}: {len(poems)} 篇")
        all_poems.extend(poems)
    os.makedirs(os.path.dirname(out_path) or ".", exist_ok=True)
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(all_poems, f, ensure_ascii=False, indent=2)
    print(f"\n合计: {len(all_poems)} 篇 → {out_path}")

if __name__ == "__main__":
    main()
