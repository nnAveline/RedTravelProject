const fs = require('fs');
const path = require('path');

// ====== 1. 解析 Markdown，提取 景点名 → 描述 ======
const mdPath = path.join(__dirname, 'docs', '新疆维吾尔自治区红色旅游指南.md');
const mdText = fs.readFileSync(mdPath, 'utf-8');

const lines = mdText.split(/\r?\n/);
const descriptions = {};
let currentName = null, currentLines = [], inDescription = false;

for (let i = 0; i < lines.length; i++) {
  const line = lines[i];
  const titleMatch = line.match(/^## \*\*(.+?)\*\*$/);
  if (titleMatch) {
    if (currentName && currentLines.length > 0) {
      const desc = cleanDescription(currentLines);
      if (desc) descriptions[currentName] = desc;
    }
    currentName = titleMatch[1].trim();
    currentLines = [];
    inDescription = true;
    continue;
  }
  if (!inDescription || !currentName) continue;
  if (line.match(/^(地址|电话)：/)) continue;
  // 停止标记：%%、人物介绍、景点链接（及其前面的 * 号）
  if (line.match(/^%%\s*$/)
      || line.match(/^\*?\s*\*\*人物介绍\*\*$/)
      || line.match(/^\*?\s*\*\*景点链接\*\*$/)) {
    inDescription = false;
    if (currentLines.length > 0) {
      const desc = cleanDescription(currentLines);
      if (desc) descriptions[currentName] = desc;
    }
    currentName = null; currentLines = [];
    continue;
  }
  const trimmed = line.trim();
  // 跳过 % 开头的行、单独的 * 号行、链接列表项行
  if (trimmed.startsWith('%') || /^\*(\s|$)/.test(trimmed) || trimmed.startsWith('- [')) continue;
  if (trimmed) {
    currentLines.push(trimmed);
  } else if (currentLines.length > 0 && !currentLines[currentLines.length - 1].endsWith('。')) {
    currentLines.push('');
  }
}
if (currentName && currentLines.length > 0) {
  const desc = cleanDescription(currentLines);
  if (desc) descriptions[currentName] = desc;
}

function cleanDescription(lines) {
  let text = lines.filter(l => l !== '').join('')
    .replace(/!\[.*?\]\(.*?\)/g, '')
    .replace(/<[^>]+>/g, '')
    .replace(/%%/g, '')
    .replace(/\s+/g, '')
    .trim();
  if (!text || /^\d+$/.test(text)) return '';
  return text;
}

console.log('从 Markdown 提取了 ' + Object.keys(descriptions).length + ' 个景点描述');

// ====== 2. 匹配引擎（安全策略） ======
const jsonPath = path.join(__dirname, 'src', 'main', 'resources', 'data', 'landmarks-detail.json');
const jsonData = JSON.parse(fs.readFileSync(jsonPath, 'utf-8'));

function normalize(s) {
  return s.replace(/[（(].*?[）)]/g, '').replace(/[-\s]+/g, '').trim();
}

// 常见地点类型后缀（按长度降序，确保优先匹配长后缀）
const TYPE_SUFFIXES = [
  '爱国主义教育基地展馆', '青少年爱国主义教育基地',
  '爱国主义教育展览馆', '爱国主义教育基地',
  '新时代文明实践所', '民族团结教育基地',
  '共同体意识教育基地',
  '博物馆', '纪念馆', '陈列馆', '展览馆', '纪念园',
  '烈士陵园', '陵园', '旧址', '遗址', '故居',
  '文化展示馆', '展示馆', '展馆', 
  '军博园', '主题馆', '史馆', '哨所', '景区',
  '风景区', '公园', '广场', '教育基地', '实践所',
  '纪念地', '博览园',
  '园区', '园', '馆', '所', '区',
];

/** 去除地名中的类型后缀，返回 { core, type } */
function extractCoreAndType(name) {
  let n = normalize(name);
  for (const s of TYPE_SUFFIXES) {
    if (n.endsWith(s) && n.length > s.length) {
      return { core: n.slice(0, -s.length), type: s };
    }
  }
  return { core: n, type: '' };
}

/**
 * 判断两个名称是否匹配。策略：
 * 1. 精确匹配（去括号后）
 * 2. 子串包含
 * 3. 核心名匹配（同类型 + 核心名包含关系）
 */
function isMatch(jsonName, mdName) {
  const j = normalize(jsonName);
  const m = normalize(mdName);
  if (!j || !m) return false;

  // 策略1: 精确匹配
  if (j === m) return true;

  // 策略2: 子串包含
  if (j.includes(m) || m.includes(j)) return true;

  // 策略3: 核心名匹配 —— 同类型 + 核心名有包含关系
  const jct = extractCoreAndType(jsonName);
  const mct = extractCoreAndType(mdName);

  // 类型必须明确且相同
  if (!jct.type || !mct.type || jct.type !== mct.type) return false;

  const jc = jct.core, mc = mct.core;
  if (!jc || !mc || jc.length < 2 || mc.length < 2) return false;

  if (jc === mc) return true;
  if (jc.includes(mc) || mc.includes(jc)) return true;

  return false;
}

// 收集 JSON 中简介为空的条目
const emptyEntries = [];
for (const [key, entry] of Object.entries(jsonData)) {
  const desc = entry['简介'] && entry['简介'].zh ? entry['简介'].zh.trim() : '';
  if (!desc) {
    emptyEntries.push({ key, entry, title: entry.title?.zh || '' });
  }
}
console.log('JSON 中简介为空的条目: ' + emptyEntries.length);

const usedMD = new Set();
const matched = [];
const unmatchedJSON = [];

for (const item of emptyEntries) {
  let found = null;
  for (const mdName of Object.keys(descriptions)) {
    if (usedMD.has(mdName)) continue;
    if (isMatch(item.title, mdName)) {
      found = mdName;
      break;
    }
  }
  if (found) {
    jsonData[item.key]['简介'].zh = descriptions[found];
    usedMD.add(found);
    matched.push({ jsonTitle: item.title, mdName: found });
    const jt = extractCoreAndType(item.title);
    const mt = extractCoreAndType(found);
    console.log('[OK] ' + item.title + '  <--  ' + found + '  | ' + jt.core + '/' + jt.type + ' ~ ' + mt.core + '/' + mt.type);
  } else {
    unmatchedJSON.push(item.title);
    const jt = extractCoreAndType(item.title);
    console.log('[--] 未匹配: ' + item.title + '  | 核心: ' + jt.core + ', 类型: ' + (jt.type || '无'));
  }
}

// 未被使用的 MD 描述
const unmatchedMD = [];
for (const mdName of Object.keys(descriptions)) {
  if (!usedMD.has(mdName)) unmatchedMD.push(mdName);
}

// 写回 JSON
fs.writeFileSync(jsonPath, JSON.stringify(jsonData, null, 2), 'utf-8');

// 汇总日志
const log = [];
log.push('');
log.push('===== 汇总 =====');
log.push('MD 景点总数: ' + Object.keys(descriptions).length);
log.push('JSON 中简介原本为空: ' + emptyEntries.length);
log.push('成功匹配并写入: ' + matched.length);
matched.forEach(m => log.push('  [OK] ' + m.jsonTitle + ' => ' + m.mdName));
log.push('');
log.push('JSON 中仍未匹配 (' + unmatchedJSON.length + '个):');
unmatchedJSON.forEach(n => log.push('  [--] ' + n));
log.push('');
log.push('MD 中未被使用 (' + unmatchedMD.length + '个):');
unmatchedMD.forEach(n => log.push('  - ' + n));

console.log(log.join('\n'));
fs.writeFileSync('_match_log.txt', log.join('\n'), 'utf-8');
