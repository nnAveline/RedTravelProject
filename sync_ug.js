const fs = require('fs');
const path = require('path');

const txtPath = path.join(__dirname, 'src', 'main', 'resources', 'data', 'history.txt');
const jsonPath = path.join(__dirname, 'src', 'main', 'resources', 'data', 'history-events.json');

let txtContent = fs.readFileSync(txtPath, 'utf8');

// Fix the 2 known problematic patterns where ASCII " is used as Chinese quotes:
// 1. title.zh: ""一带一路"..."  ->  "\u201C一带一路\u201D..."
// 2. detail.zh: ...年，"一带一路"...  ->  ...年，\u201C一带一路\u201D...
// The " around 一带一路 are ASCII 0x22, not Unicode curly quotes

// Fix title: "zh":""一带一路"倡议提出" 
txtContent = txtContent.replace(
  /"zh":""一带一路"倡议提出"/g,
  '"zh":"\u201C一带一路\u201D倡议提出"'
);

// Fix detail: "zh":"2013年，"一带一路"倡议提出，
txtContent = txtContent.replace(
  /"zh":"2013年，"一带一路"倡议提出，/g,
  '"zh":"2013年，\u201C一带一路\u201D倡议提出，'
);

let txtData;
try {
  txtData = JSON.parse(txtContent);
  console.log('JSON parse succeeded');
} catch (e) {
  console.error('Still failed: ' + e.message.substring(0, 300));
  process.exit(1);
}

const jsonData = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));

// Build lookup from history.txt by year
const txtMap = new Map();
for (const item of txtData) {
  txtMap.set(item.year, item);
}

// Merge ug fields into history-events.json
let count = 0;
for (const jsonItem of jsonData) {
  const txtItem = txtMap.get(jsonItem.year);
  if (!txtItem) {
    console.warn(`Year ${jsonItem.year} not found in history.txt`);
    continue;
  }

  if (txtItem.title && txtItem.title.ug) {
    jsonItem.title.ug = txtItem.title.ug;
    count++;
  }
  if (txtItem.desc && txtItem.desc.ug) {
    jsonItem.desc.ug = txtItem.desc.ug;
    count++;
  }
  if (txtItem.detail && txtItem.detail.ug) {
    jsonItem.detail.ug = txtItem.detail.ug;
    count++;
  }
  for (let i = 0; i < jsonItem.images.length; i++) {
    const txtImg = txtItem.images && txtItem.images[i];
    if (txtImg && txtImg.caption && txtImg.caption.ug) {
      jsonItem.images[i].caption.ug = txtImg.caption.ug;
      count++;
    }
  }
}

fs.writeFileSync(jsonPath, JSON.stringify(jsonData, null, 2), 'utf8');
console.log(`Done! ${count} ug fields synced to history-events.json`);
