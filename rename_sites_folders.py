# -*- coding: utf-8 -*-
"""
按数据库 folder 字段重命名 zjl/images/sites/ 下的景点文件夹及其内部图片。
规则：文件夹名、图片前缀名都以 DB 的 folder 字段为准（/images/{folder}/{folder}_N.png）。
"""
import os, sys, json

SITES = r"C:/Users/26421/Downloads/zjl/images/sites"
DB_TXT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "_db_folders.txt")

def norm(s):
    s = s.replace("·", "").replace("・", "")
    s = s.replace("“", "").replace("”", "").replace('"', "").replace(" ", "").replace("\u3000", "")
    return s

# 1. 加载 DB folder（唯一）
db_folders = []
for line in open(DB_TXT, encoding="utf-8"):
    line = line.rstrip("\n")
    if "\t" in line:
        sid, folder = line.split("\t", 1)
        if folder not in db_folders:
            db_folders.append(folder)
db_set = set(db_folders)

# 2. 列出 sites 现有文件夹
site_names = [n for n in os.listdir(SITES) if os.path.isdir(os.path.join(SITES, n))]
site_set = set(site_names)

# 3. 生成改名计划
claimed = set()
renames = []          # (old, new)
unmatched = []        # sites 文件夹找不到 DB 对应
warn_files = []       # 文件夹内无法按规则改名的文件

for f in db_folders:
    if f in site_set:
        claimed.add(f)  # 已精确匹配
        continue
    cands = [s for s in site_names if s not in claimed and norm(s) == norm(f)]
    if len(cands) == 1:
        renames.append((cands[0], f)); claimed.add(cands[0]); continue
    cands2 = [s for s in site_names if s not in claimed and norm(s).endswith(norm(f)) and norm(s) != norm(f)]
    if len(cands2) == 1:
        renames.append((cands2[0], f)); claimed.add(cands2[0]); continue
    unmatched.append(f)

for s in site_names:
    if s not in claimed:
        unmatched.append(f"(sites无DB对应) {s}")

print("=== 改名计划 ===")
for old, new in renames:
    print(f"  [{old}]  ->  [{new}]")
if unmatched:
    print("=== 未匹配（需要人工处理）===")
    for u in unmatched:
        print(f"  {u}")

if not renames:
    print("没有需要改名的文件夹。")
    sys.exit(0)

# 4. 执行改名（文件夹 + 内部文件）
def do_rename(old, new):
    old_dir = os.path.join(SITES, old)
    new_dir = os.path.join(SITES, new)
    files = os.listdir(old_dir)
    for fn in files:
        if fn.startswith(old):
            new_fn = new + fn[len(old):]
            os.rename(os.path.join(old_dir, fn), os.path.join(old_dir, new_fn))
        else:
            warn_files.append((old, fn))
    os.rename(old_dir, new_dir)
    print(f"  ✓ 已改名文件夹 [{old}] -> [{new}]，内部文件 {len(files)} 个")

for old, new in renames:
    do_rename(old, new)

print()
print("=== 无法自动改名的文件（未以旧文件夹名开头）===")
for d, fn in warn_files:
    print(f"  {d}/: {fn}")
print("全部完成。")
