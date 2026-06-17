"""
新疆红色历史知识点提取工具
基于LLM的结构化知识抽取，支持DeepSeek/OpenAI API
"""

import json
import os
import re
from typing import List, Optional, Dict, Any
from dataclasses import dataclass, field, asdict
from datetime import datetime
from enum import Enum

# 第三方库（需要安装）
try:
    from openai import OpenAI
except ImportError:
    print("请安装openai库: pip install openai")

try:
    import markdown
except ImportError:
    print("请安装markdown库: pip install markdown")


class APIProvider(Enum):
    """支持的API提供商"""
    DEEPSEEK = "deepseek"
    OPENAI = "openai"


@dataclass
class HistoricalEvent:
    """历史事件"""
    year: int
    event_name: str
    location: Optional[str] = None
    description: str = ""
    significance: Optional[str] = None
    source_paragraph: int = 0


@dataclass
class HistoricalFigure:
    """历史人物"""
    name: str
    title: Optional[str] = None
    deeds: str = ""
    related_events: List[str] = field(default_factory=list)
    source_paragraph: int = 0


@dataclass
class PolicyMeasure:
    """政策措施"""
    name: str
    year: Optional[int] = None
    description: str = ""
    impact: Optional[str] = None


@dataclass
class Organization:
    """组织机构"""
    name: str
    establishment_year: Optional[int] = None
    location: Optional[str] = None
    description: str = ""


@dataclass
class Location:
    """地理位置"""
    name: str
    location_type: str = ""
    description: str = ""


@dataclass
class StatisticalData:
    """统计数据"""
    value: str
    unit: Optional[str] = None
    year: Optional[int] = None
    description: str = ""


@dataclass
class QAItem:
    """知识库问答项（对应 data/qa.json）"""
    id: str = ""
    question: Dict[str, str] = field(default_factory=dict)
    answer: Dict[str, str] = field(default_factory=dict)
    category: Dict[str, str] = field(default_factory=dict)
    source_fact: str = ""


@dataclass
class QuizQuestion:
    """答题题目（对应 data/quiz.json）"""
    id: str = ""
    type: str = "single"
    question: Dict[str, str] = field(default_factory=dict)
    options: Optional[Dict[str, List[str]]] = None
    correctIndex: Optional[int] = None
    correctIndices: Optional[List[int]] = None
    correctText: Optional[Dict[str, str]] = None
    category: Dict[str, str] = field(default_factory=dict)
    explanation: Dict[str, str] = field(default_factory=dict)


@dataclass
class KnowledgePoint:
    """知识点（整合所有类型）"""
    events: List[HistoricalEvent] = field(default_factory=list)
    figures: List[HistoricalFigure] = field(default_factory=list)
    policies: List[PolicyMeasure] = field(default_factory=list)
    organizations: List[Organization] = field(default_factory=list)
    locations: List[Location] = field(default_factory=list)
    statistics: List[StatisticalData] = field(default_factory=list)
    raw_facts: List[str] = field(default_factory=list)
    qa_items: List[QAItem] = field(default_factory=list)
    quiz_questions: List[QuizQuestion] = field(default_factory=list)


class MarkdownTextExtractor:
    """Markdown文本提取器"""

    def __init__(self):
        self.html_tag_pattern = re.compile(r'<[^>]+>')

    def extract_text(self, markdown_file_path: str) -> List[tuple]:
        """
        从Markdown文件中提取纯文本和段落索引
        返回: List[(段落索引, 纯文本)]
        """
        with open(markdown_file_path, 'r', encoding='utf-8') as f:
            content = f.read()

        lines = content.split('\n')
        paragraphs = []
        current_paragraph = []
        paragraph_index = 0

        for line in lines:
            if line.strip() == '' or line.strip().startswith('<!--'):
                if current_paragraph:
                    text = ' '.join(current_paragraph)
                    text = self.html_tag_pattern.sub('', text).strip()
                    if text:
                        paragraphs.append((paragraph_index, text))
                        paragraph_index += 1
                        current_paragraph = []
            elif line.strip().startswith('#'):
                if current_paragraph:
                    text = ' '.join(current_paragraph)
                    text = self.html_tag_pattern.sub('', text).strip()
                    if text:
                        paragraphs.append((paragraph_index, text))
                        paragraph_index += 1
                        current_paragraph = []
                text = self.html_tag_pattern.sub('', line).strip()
                if text:
                    paragraphs.append((paragraph_index, text))
                    paragraph_index += 1
            else:
                cleaned_line = self.html_tag_pattern.sub('', line).strip()
                if cleaned_line:
                    current_paragraph.append(cleaned_line)

        if current_paragraph:
            text = ' '.join(current_paragraph)
            text = self.html_tag_pattern.sub('', text).strip()
            if text:
                paragraphs.append((paragraph_index, text))

        return paragraphs


class KnowledgeExtractor:
    """基于LLM的知识提取器"""

    EXTRACTION_PROMPT = """你是一位专业的历史知识抽取专家。请从以下文本中提取结构化的历史知识点。

## 提取要求

### 1. 历史事件（events）
- 年份（必须是数字）
- 事件名称
- 发生地点（如有）
- 事件描述
- 历史意义（如有）

### 2. 历史人物（figures）
- 姓名
- 职务/称谓（如有）
- 主要事迹
- 相关事件

### 3. 政策措施（policies）
- 政策名称
- 出台年份（如有）
- 主要内容
- 历史影响（如有）

### 4. 组织机构（organizations）
- 机构名称
- 成立年份（如有）
- 所在地（如有）
- 机构简介

### 5. 地理位置（locations）
- 地名
- 地点类型（如：县市、景区、遗址等）
- 简要描述

### 6. 统计数据（statistics）
- 具体数值
- 单位
- 对应年份（如有）
- 数据说明

### 7. 客观史实（raw_facts）
- 其他重要客观事实，每条不超过50字

### 8. 知识库问答（qa_items）
为前端知识库 Tab 生成可搜索问答，字段必须满足 data/qa.json：
- id：可为空，程序会自动补全
- question：多语言对象，至少填写 zh，例如 {{"zh":"问题","en":"","ug":""}}
- answer：多语言对象，至少填写 zh，必须基于原文事实
- category：多语言对象，至少填写 zh，可用“历史/人物/地标/精神/组织/数据”
- source_fact：支撑该问答的原文事实短句

### 9. 答题题库（quiz_questions）
为前端答题 Tab 生成题目，字段必须满足 data/quiz.json 和 QA.vue：
- id：可为空，程序会自动补全
- type：只能是 single、multiple、fill
- question：多语言对象，至少填写 zh
- category：多语言对象，至少填写 zh
- explanation：多语言对象，至少填写 zh，解释正确答案依据
- single 必须有 options（多语言选项数组，zh 至少4项）和 correctIndex（0开始）
- multiple 必须有 options（多语言选项数组，zh 至少4项）和 correctIndices（0开始数组）
- fill 必须有 correctText（多语言对象），题干用 ____ 标出填空位置
- 干扰项必须合理但不能改变史实；不要编造题目依据

## 注意事项
- 只提取文中明确提到的信息，不要推测
- 年份必须是四位数字年份
- 地点尽量具体到县市
- 按原文顺序提取
- qa_items 和 quiz_questions 只围绕文本中清楚、可验证的信息生成
- 每段文本最多生成 5 条 qa_items、5 道 quiz_questions，优先选择人物、地点、年份、事件意义等适合提问的事实

#\
    # 
    # 112333
    # 0输出，结构如下：
{{
    "events": [...],
    "figures": [...],
    "policies": [...],
    "organizations": [...],
    "locations": [...],
    "statistics": [...],
    "raw_facts": [...],
    "qa_items": [...],
    "quiz_questions": [...]
}}

## 待处理文本：
{text}

请开始提取："""

    def __init__(
        self,
        api_key: str,
        api_provider: APIProvider = APIProvider.DEEPSEEK,
        model: str = "deepseek-chat"
    ):
        self.api_key = api_key
        self.api_provider = api_provider
        self.model = model
        self._init_client()

    def _init_client(self):
        """初始化API客户端"""
        if self.api_provider == APIProvider.DEEPSEEK:
            self.client = OpenAI(
                api_key=self.api_key,
                base_url="https://api.deepseek.com"
            )
        else:
            self.client = OpenAI(api_key=self.api_key)

    def extract_from_text(self, text: str) -> KnowledgePoint:
        """从单段文本中提取知识"""
        prompt = self.EXTRACTION_PROMPT.format(text=text)

        try:
            response = self.client.chat.completions.create(
                model=self.model,
                messages=[
                    {
                        "role": "system",
                        "content": "你是一个专业的历史知识抽取助手。你必须仅输出一个合法的JSON对象，不要有任何解释性文字。"
                    },
                    {
                        "role": "user",
                        "content": prompt
                    }
                ],
                temperature=0.1,
                max_tokens=4000
            )

            content = response.choices[0].message.content.strip()
            
            # 更加鲁棒的JSON提取逻辑
            json_match = re.search(r'\{.*\}', content, re.DOTALL)
            if json_match:
                content = json_match.group(0)
            else:
                # 如果没找到大括号，尝试清理掉可能的Markdown代码块标记
                content = re.sub(r'^```json\s*', '', content)
                content = re.sub(r'^```\s*', '', content)
                content = re.sub(r'\s*```$', '', content)
            
            content = content.strip()

            try:
                data = json.loads(content)
                if not isinstance(data, dict):
                    print(f"警告: 模型返回的不是JSON对象 (类型: {type(data)})")
                    return KnowledgePoint()
                return self._parse_knowledge_point(data)
            except json.JSONDecodeError as e:
                print(f"JSON解析失败: {e}")
                print(f"尝试解析的内容前200字符: {content[:200]}")
                return KnowledgePoint()
        except Exception as e:
            print(f"API调用或解析过程中发生异常: {type(e).__name__}: {e}")
            import traceback
            traceback.print_exc()
            return KnowledgePoint()

    def _parse_knowledge_point(self, data: Dict[str, Any]) -> KnowledgePoint:
        """解析JSON数据到KnowledgePoint对象"""
        knowledge = KnowledgePoint()

        for event_data in data.get('events', []):
            if isinstance(event_data, dict):
                knowledge.events.append(HistoricalEvent(
                    year=event_data.get('year', 0),
                    event_name=event_data.get('event_name', ''),
                    location=event_data.get('location'),
                    description=event_data.get('description', ''),
                    significance=event_data.get('significance')
                ))

        for figure_data in data.get('figures', []):
            if isinstance(figure_data, dict):
                knowledge.figures.append(HistoricalFigure(
                    name=figure_data.get('name', ''),
                    title=figure_data.get('title'),
                    deeds=figure_data.get('deeds', ''),
                    related_events=figure_data.get('related_events', [])
                ))

        for policy_data in data.get('policies', []):
            if isinstance(policy_data, dict):
                knowledge.policies.append(PolicyMeasure(
                    name=policy_data.get('name', ''),
                    year=policy_data.get('year'),
                    description=policy_data.get('description', ''),
                    impact=policy_data.get('impact')
                ))

        for org_data in data.get('organizations', []):
            if isinstance(org_data, dict):
                knowledge.organizations.append(Organization(
                    name=org_data.get('name', ''),
                    establishment_year=org_data.get('establishment_year'),
                    location=org_data.get('location'),
                    description=org_data.get('description', '')
                ))

        for loc_data in data.get('locations', []):
            if isinstance(loc_data, dict):
                knowledge.locations.append(Location(
                    name=loc_data.get('name', ''),
                    location_type=loc_data.get('location_type', ''),
                    description=loc_data.get('description', '')
                ))

        for stat_data in data.get('statistics', []):
            if isinstance(stat_data, dict):
                knowledge.statistics.append(StatisticalData(
                    value=stat_data.get('value', ''),
                    unit=stat_data.get('unit'),
                    year=stat_data.get('year'),
                    description=stat_data.get('description', '')
                ))

        knowledge.raw_facts = [
            str(fact).strip()
            for fact in data.get('raw_facts', [])
            if str(fact).strip()
        ]

        for qa_data in data.get('qa_items', []):
            qa_item = self._parse_qa_item(qa_data)
            if qa_item:
                knowledge.qa_items.append(qa_item)

        for quiz_data in data.get('quiz_questions', []):
            quiz_question = self._parse_quiz_question(quiz_data)
            if quiz_question:
                knowledge.quiz_questions.append(quiz_question)

        return knowledge

    @staticmethod
    def _i18n_text(value: Any) -> Dict[str, str]:
        """归一化为后端 LocaleResolver 支持的多语言对象。"""
        result = {"zh": "", "en": "", "ug": ""}
        if isinstance(value, dict):
            for locale in result:
                text = value.get(locale, "")
                result[locale] = str(text).strip() if text is not None else ""
        elif value is not None:
            result["zh"] = str(value).strip()
        return result

    @staticmethod
    def _i18n_options(value: Any) -> Dict[str, List[str]]:
        result = {"zh": [], "en": [], "ug": []}
        if isinstance(value, dict):
            for locale in result:
                items = value.get(locale, [])
                if isinstance(items, list):
                    result[locale] = [str(item).strip() for item in items if str(item).strip()]
        elif isinstance(value, list):
            result["zh"] = [str(item).strip() for item in value if str(item).strip()]
        return result

    @staticmethod
    def _int_or_none(value: Any) -> Optional[int]:
        if value is None:
            return None
        try:
            return int(value)
        except (TypeError, ValueError):
            return None

    @staticmethod
    def _int_list(value: Any) -> List[int]:
        if not isinstance(value, list):
            return []
        result = []
        for item in value:
            parsed = KnowledgeExtractor._int_or_none(item)
            if parsed is not None and parsed not in result:
                result.append(parsed)
        return sorted(result)

    @staticmethod
    def _has_zh(value: Dict[str, Any]) -> bool:
        return bool(str(value.get("zh", "")).strip())

    def _parse_qa_item(self, data: Any) -> Optional[QAItem]:
        if not isinstance(data, dict):
            return None

        question = self._i18n_text(data.get("question"))
        answer = self._i18n_text(data.get("answer"))
        if not self._has_zh(question) or not self._has_zh(answer):
            return None

        return QAItem(
            id=str(data.get("id", "")).strip(),
            question=question,
            answer=answer,
            category=self._i18n_text(data.get("category", "知识")),
            source_fact=str(data.get("source_fact", "")).strip()
        )

    def _parse_quiz_question(self, data: Any) -> Optional[QuizQuestion]:
        if not isinstance(data, dict):
            return None

        q_type = str(data.get("type", "")).strip().lower()
        if q_type not in {"single", "multiple", "fill"}:
            return None

        question = self._i18n_text(data.get("question"))
        explanation = self._i18n_text(data.get("explanation"))
        if not self._has_zh(question) or not self._has_zh(explanation):
            return None

        quiz = QuizQuestion(
            id=str(data.get("id", "")).strip(),
            type=q_type,
            question=question,
            category=self._i18n_text(data.get("category", "知识")),
            explanation=explanation
        )

        if q_type in {"single", "multiple"}:
            options = self._i18n_options(data.get("options"))
            if len(options["zh"]) < 2:
                return None
            quiz.options = options

            if q_type == "single":
                correct_index = self._int_or_none(data.get("correctIndex"))
                if correct_index is None or correct_index < 0 or correct_index >= len(options["zh"]):
                    return None
                quiz.correctIndex = correct_index
            else:
                correct_indices = self._int_list(data.get("correctIndices"))
                if not correct_indices or any(index >= len(options["zh"]) for index in correct_indices):
                    return None
                quiz.correctIndices = correct_indices
        else:
            correct_text = self._i18n_text(data.get("correctText"))
            if not self._has_zh(correct_text):
                return None
            quiz.correctText = correct_text

        return quiz

    def process_file(
        self,
        file_path: str,
        chunk_size: int = 3000,
        output_path: Optional[str] = None
    ) -> KnowledgePoint:
        """
        处理整个文件，提取所有知识点

        Args:
            file_path: Markdown文件路径
            chunk_size: 每段文本的最大字符数
            output_path: 可选，输出JSON文件路径

        Returns:
            合并后的KnowledgePoint对象
        """
        extractor = MarkdownTextExtractor()
        paragraphs = extractor.extract_text(file_path)

        combined_knowledge = KnowledgePoint()
        current_chunk = []
        current_length = 0

        for idx, (para_idx, text) in enumerate(paragraphs):
            if current_length + len(text) > chunk_size and current_chunk:
                combined_text = '\n'.join([t for _, t in current_chunk])
                print(f"正在处理段落 {current_chunk[0][0]} - {idx-1} ...")

                try:
                    chunk_knowledge = self.extract_from_text(combined_text)
                    combined_knowledge = self._merge_knowledge(
                        combined_knowledge, chunk_knowledge
                    )
                except Exception as e:
                    print(f"处理失败: {e}")

                current_chunk = []
                current_length = 0

            current_chunk.append((para_idx, text))
            current_length += len(text)

        if current_chunk:
            combined_text = '\n'.join([t for _, t in current_chunk])
            print(f"正在处理段落 {current_chunk[0][0]} - {current_chunk[-1][0]} ...")
            try:
                chunk_knowledge = self.extract_from_text(combined_text)
                combined_knowledge = self._merge_knowledge(
                    combined_knowledge, chunk_knowledge
                )
            except Exception as e:
                print(f"处理失败: {e}")

        if output_path:
            self.save_to_json(combined_knowledge, output_path)

        return combined_knowledge

    def _merge_knowledge(
        self, k1: KnowledgePoint, k2: KnowledgePoint
    ) -> KnowledgePoint:
        """合并两个KnowledgePoint对象"""
        merged = KnowledgePoint()
        merged.events = k1.events + k2.events
        merged.figures = k1.figures + k2.figures
        merged.policies = k1.policies + k2.policies
        merged.organizations = k1.organizations + k2.organizations
        merged.locations = k1.locations + k2.locations
        merged.statistics = k1.statistics + k2.statistics
        merged.raw_facts = k1.raw_facts + k2.raw_facts
        merged.qa_items = k1.qa_items + k2.qa_items
        merged.quiz_questions = k1.quiz_questions + k2.quiz_questions
        return merged

    @staticmethod
    def _with_unique_ids(items: List[Dict[str, Any]], prefix: str) -> List[Dict[str, Any]]:
        """补齐并修正重复 id，避免前端 v-for 和后端查题冲突。"""
        used = set()
        result = []
        for index, item in enumerate(items, start=1):
            normalized = dict(item)
            raw_id = str(normalized.get("id", "")).strip()
            item_id = raw_id or f"{prefix}{index}"
            if item_id in used:
                item_id = f"{prefix}{index}"
            while item_id in used:
                index += 1
                item_id = f"{prefix}{index}"
            normalized["id"] = item_id
            used.add(item_id)
            result.append(normalized)
        return result

    @staticmethod
    def _compact_quiz_dict(item: QuizQuestion) -> Dict[str, Any]:
        data = asdict(item)
        return {key: value for key, value in data.items() if value is not None}

    def save_to_json(self, knowledge: KnowledgePoint, output_path: str):
        """保存知识点到JSON文件"""
        qa_items = self._with_unique_ids(
            [asdict(item) for item in knowledge.qa_items],
            "qa"
        )
        quiz_questions = self._with_unique_ids(
            [self._compact_quiz_dict(item) for item in knowledge.quiz_questions],
            "q"
        )
        output = {
            'events': [asdict(e) for e in knowledge.events],
            'figures': [asdict(f) for f in knowledge.figures],
            'policies': [asdict(p) for p in knowledge.policies],
            'organizations': [asdict(o) for o in knowledge.organizations],
            'locations': [asdict(l) for l in knowledge.locations],
            'statistics': [asdict(s) for s in knowledge.statistics],
            'raw_facts': knowledge.raw_facts,
            'qa_items': qa_items,
            'quiz_questions': quiz_questions,
            'extracted_at': datetime.now().isoformat()
        }

        with open(output_path, 'w', encoding='utf-8') as f:
            json.dump(output, f, ensure_ascii=False, indent=2)

        print(f"知识点已保存到: {output_path}")

    def save_app_data(
        self,
        knowledge: KnowledgePoint,
        qa_output_path: str,
        quiz_output_path: str
    ):
        """单独导出 Spring Boot 直接加载的 qa.json 和 quiz.json 格式。"""
        qa_items = self._with_unique_ids(
            [asdict(item) for item in knowledge.qa_items],
            "qa"
        )
        quiz_questions = self._with_unique_ids(
            [self._compact_quiz_dict(item) for item in knowledge.quiz_questions],
            "q"
        )

        with open(qa_output_path, 'w', encoding='utf-8') as f:
            json.dump(qa_items, f, ensure_ascii=False, indent=2)
        with open(quiz_output_path, 'w', encoding='utf-8') as f:
            json.dump(quiz_questions, f, ensure_ascii=False, indent=2)

        print(f"知识库问答已保存到: {qa_output_path}")
        print(f"答题题库已保存到: {quiz_output_path}")


def main():
    """主函数示例"""
    api_key = os.getenv("DEEPSEEK_API_KEY")
    if not api_key:
        print("错误：请设置环境变量 DEEPSEEK_API_KEY")
        print("设置方法：")
        print("  Windows: set DEEPSEEK_API_KEY=your-api-key")
        print("  Linux/Mac: export DEEPSEEK_API_KEY=your-api-key")
        return

    extractor = KnowledgeExtractor(
        api_key=api_key,
        api_provider=APIProvider.DEEPSEEK,
        model="deepseek-chat"
    )

    input_file = "新疆红色.md"
    output_file = "extracted_knowledge.json"
    qa_output_file = os.getenv("QA_OUTPUT_FILE")
    quiz_output_file = os.getenv("QUIZ_OUTPUT_FILE")

    print(f"开始处理文件: {input_file}")
    knowledge = extractor.process_file(
        file_path=input_file,
        chunk_size=3000,
        output_path=output_file
    )

    if qa_output_file and quiz_output_file:
        extractor.save_app_data(
            knowledge,
            qa_output_path=qa_output_file,
            quiz_output_path=quiz_output_file
        )

    print(f"\n提取完成！")
    print(f"- 历史事件: {len(knowledge.events)} 条")
    print(f"- 历史人物: {len(knowledge.figures)} 条")
    print(f"- 政策措施: {len(knowledge.policies)} 条")
    print(f"- 组织机构: {len(knowledge.organizations)} 条")
    print(f"- 地理位置: {len(knowledge.locations)} 条")
    print(f"- 统计数据: {len(knowledge.statistics)} 条")
    print(f"- 客观史实: {len(knowledge.raw_facts)} 条")
    print(f"- 知识库问答: {len(knowledge.qa_items)} 条")
    print(f"- 答题题目: {len(knowledge.quiz_questions)} 道")
    if not (qa_output_file and quiz_output_file):
        print("- 如需导出后端数据文件，可设置 QA_OUTPUT_FILE 和 QUIZ_OUTPUT_FILE 环境变量")


if __name__ == "__main__":
    main()