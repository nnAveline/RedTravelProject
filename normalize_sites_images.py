# -*- coding: utf-8 -*-
"""
规范化 sites 图片树：
1) 每个文件夹内的图片统一命名为 {文件夹名}_{N}.png（以 DB folder 为准，文件夹名已是 DB 名）
2) 无论原文件是 jpg/png/webp，一律用 Pillow 转成真正的 PNG，保证扩展名与内容一致
用法: python normalize_sites_images.py <根目录> [--apply]
"""
import os, re, sys
from PIL import Image

def convert_png(src, dst):
    """用 Pillow 读取任意图片并写为 PNG 到 dst（先写临时文件再替换，避免半截文件）"""
    with Image.open(src) as im:
        tmp = dst + ".tmp.png"
        im.save(tmp, "PNG")
    os.replace(tmp, dst)

def is_real_png(path):
    with open(path, "rb") as f:
        return f.read(8) == b"\x89PNG\r\n\x1a\n"

def norm(s):
    s = s.replace("·", "").replace("・", "")
    s = s.replace("“", "").replace("”", "").replace('"', "").replace(" ", "").replace("　", "")
    return s

def normalize_tree(root, apply=False):
    changes = []
    conflicts = []
    skipped = []
    unrelated = []  # 文件夹里与该文件夹名无关的图片（疑似错位，需人工决定）
    for d in sorted(os.listdir(root)):
        dp = os.path.join(root, d)
        if not os.path.isdir(dp):
            continue
        for fn in sorted(os.listdir(dp)):
            full = os.path.join(dp, fn)
            if not os.path.isfile(full) or fn.startswith("desktop.ini"):
                continue
            base, ext = os.path.splitext(fn)
            m = re.match(r"^(.*)_(\d+)$", base)
            if not m:
                skipped.append((d, fn))
                continue
            prefix, n = m.group(1), m.group(2)
            # 归属校验：文件名前缀必须与文件夹名相关，否则判定为错位图片
            if prefix == d or norm(prefix) == norm(d) or d in prefix or norm(d) in norm(prefix):
                related = True
            else:
                related = False
            if not related:
                unrelated.append((d, fn))
                continue
            target = os.path.join(dp, f"{d}_{n}.png")
            if target == full:
                if is_real_png(full):
                    continue  # 已符合规范
                # 同名但内容不是 PNG（png 扩展名包着 jpg/webp）→ 转真实 PNG
                changes.append((d, fn, os.path.basename(target), "convert-in-place"))
                if apply:
                    convert_png(full, target)
                continue
            if os.path.exists(target):
                conflicts.append((d, fn, target))
                continue
            changes.append((d, fn, os.path.basename(target), "rename+convert"))
            if apply:
                convert_png(full, target)
                os.remove(full)
    return changes, conflicts, skipped, unrelated

if __name__ == "__main__":
    root = sys.argv[1]
    apply = "--apply" in sys.argv
    changes, conflicts, skipped, unrelated = normalize_tree(root, apply=apply)
    print(f"根目录: {root}  (mode={'执行' if apply else '预览'})")
    print(f"将改动 {len(changes)} 个文件")
    for d, fn, tgt, how in changes:
        print(f"  [{d}/]{fn} -> {tgt}  ({how})")
    if conflicts:
        print("=== 冲突（目标已存在，跳过，需人工处理）===")
        for c in conflicts:
            print("  ", c)
    if skipped:
        print("=== 跳过（无法解析 _N 后缀）===")
        for s in skipped:
            print("  ", s)
    if unrelated:
        print("=== ⚠ 错位图片（文件与文件夹名无关，未改动，需人工决定）===")
        for d, fn in unrelated:
            print(f"  [{d}/]{fn}")
    print("完成。")
