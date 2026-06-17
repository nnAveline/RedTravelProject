import ast
import json
from pathlib import Path

quiz_path = Path("src/main/resources/data/quiz.json")
backup_path = quiz_path.with_suffix(".json.bak")

LANGS = ["zh", "en", "ug"]


def value_for_lang(data, lang):
    """从 {'zh': '...', 'en': '...', 'ug': '...'} 中取当前语言，空值回退 zh。"""
    value = data.get(lang)
    if value in (None, "", []):
        value = data.get("zh", "")
    return str(value).strip()


def parse_dict_like_string(text):
    """解析 "{'zh': '1921年'}" 或 '{"zh":"1921年"}' 这种字典字符串。"""
    try:
        data = ast.literal_eval(text)
        return data if isinstance(data, dict) else None
    except Exception:
        try:
            data = json.loads(text)
            return data if isinstance(data, dict) else None
        except Exception:
            return None


def normalize_option(option, lang):
    """
    把 "{'zh': '1921年', 'en': '', 'ug': ''}" 或 {'zh': '1921年'} 转成当前语言的纯文本。
    """
    if isinstance(option, str):
        text = option.strip()

        # 处理字符串形式的 dict，包含 Python 单引号和 JSON 双引号两种情况
        if text.startswith("{") and text.endswith("}"):
            data = parse_dict_like_string(text)
            if data is not None:
                return value_for_lang(data, lang)

        return option

    # 如果本来就是 dict，也取当前语言
    if isinstance(option, dict):
        return value_for_lang(option, lang)

    return str(option).strip()


def main():
    with quiz_path.open("r", encoding="utf-8") as f:
        quiz_data = json.load(f)

    # 备份原文件
    backup_path.write_text(
        json.dumps(quiz_data, ensure_ascii=False, indent=2),
        encoding="utf-8"
    )

    fixed_count = 0
    fixed_questions = 0

    for question in quiz_data:
        options = question.get("options")

        if not isinstance(options, dict):
            continue

        question_fixed = False

        for lang in LANGS:
            lang_options = options.get(lang)

            if not isinstance(lang_options, list):
                continue

            new_options = []
            for option in lang_options:
                fixed_option = normalize_option(option, lang)
                new_options.append(fixed_option)

                if fixed_option != option:
                    fixed_count += 1
                    question_fixed = True

            options[lang] = new_options

        if question_fixed:
            fixed_questions += 1

    with quiz_path.open("w", encoding="utf-8") as f:
        json.dump(quiz_data, f, ensure_ascii=False, indent=2)

    print(f"修复完成，共修复 {fixed_questions} 道题里的 {fixed_count} 个选项")
    print(f"原文件备份到: {backup_path}")


if __name__ == "__main__":
    main()