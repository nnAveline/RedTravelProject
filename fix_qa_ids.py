import json
import re
from pathlib import Path


CONFIGS = [
    {
        "path": Path("src/main/resources/data/qa.json"),
        "start_after_id": "qa130",
        "id_prefix": "qa",
    },
    {
        "path": Path("src/main/resources/data/quiz.json"),
        "start_after_id": "q130",
        "id_prefix": "q",
    },
]


def parse_numeric_id(value, id_prefix):
    match = re.fullmatch(rf"{re.escape(id_prefix)}(\d+)", str(value).strip())
    return int(match.group(1)) if match else None


def fix_file(path, start_after_id, id_prefix):
    backup_path = path.with_name(path.name + ".ids.bak")

    with path.open("r", encoding="utf-8") as f:
        data = json.load(f)

    if not isinstance(data, list):
        raise ValueError(f"{path} 最外层必须是数组")

    start_index = None
    start_number = parse_numeric_id(start_after_id, id_prefix)
    if start_number is None:
        raise ValueError(f"start_after_id 格式不正确: {start_after_id}")

    for index, item in enumerate(data):
        if isinstance(item, dict) and item.get("id") == start_after_id:
            start_index = index + 1
            break

    if start_index is None:
        raise ValueError(f"{path} 中没有找到分界 id: {start_after_id}")

    backup_path.write_text(
        json.dumps(data, ensure_ascii=False, indent=2),
        encoding="utf-8"
    )

    next_number = start_number + 1
    fixed_count = 0

    for item in data[start_index:]:
        if not isinstance(item, dict):
            continue

        new_id = f"{id_prefix}{next_number}"
        if item.get("id") != new_id:
            fixed_count += 1
        item["id"] = new_id
        next_number += 1

    with path.open("w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)

    print(f"修复完成：{path}")
    print(f"- 从 {start_after_id} 后开始，重排 {fixed_count} 个 id")
    print(f"- 最后一个 id: {id_prefix}{next_number - 1}")
    print(f"- 原文件备份到: {backup_path}")


def main():
    for config in CONFIGS:
        fix_file(**config)


if __name__ == "__main__":
    main()
