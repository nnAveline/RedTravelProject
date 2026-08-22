# 疆红数创 / 丝路红笺（RedTravelProject）— 项目知识沉淀

> 本文件为框架/模块知识沉淀，供新会话快速加载，避免重复读代码。更新机制：每搞懂一个模块就补充结论。

## 产品定位

- **品牌名**：丝路红笺（产品介绍/参赛文案用名）；**开发代号**：疆红数创；英文名 Xinjiang Red Travel。
- 定位：面向新疆红色文旅、"文化润疆"与"一带一路"战略的红色文旅数字化平台，主打 AIGC + AR/VR + 多语种交互。
- 核心功能：红色地标展馆、红色历史时间轴、AI 智能行程规划、RAG 知识问答（智能助教"棉棉籽籽"）、答题闯关积分、AR/VR 沉浸导览、四语种（中/维/英/俄）、管理后台、原创 IP"棉棉/籽籽"文创盲盒。
- 参赛材料见 `../产品介绍_丝路漫记_国创赛.md`（用户已改名"丝路红笺——文旅数字资产运营平台"）。
- 本次改动记录（媒体资源归档 / API Key 环境变量化 / 静态资源修复 / DB 图片修正）见 `../本次修改记录_媒体资源与环境变量.md`。

## 技术栈

| 层次 | 选型 |
|---|---|
| 前端 | Vue 3.4 + Vite 5 + Ant Design Vue 4 + vue-i18n 9 + axios + marked + three.js 0.182 + vuedraggable |
| 后端 | Spring Boot 3.2 + Java 17 + Spring Security + Spring Data JPA + Validation + Thymeleaf |
| 数据库 | MySQL 8（默认 localhost:3307，root/root，库 xjredtravel）；H2 内存库做无 MySQL 演示（profile=h2） |
| AI | DeepSeek（deepseek-chat，OpenAI 兼容接口） |
| 外部能力 | 和风天气（qweather，拼音匹配城市）、高德地图（地理编码/驾车路径规划） |
| 部署 | Docker Compose（Nginx 前端 → Spring Boot 后端 → MySQL）、deploy-fullstack.sh |

## 启动方式（本地开发）

```bash
# 后端（需 MySQL 3307 运行；无 MySQL 用 --spring.profiles.active=h2）
mvn spring-boot:run          # 或 java -jar target/xjredtravel-springboot-1.0.0.jar
# 访问 http://localhost:8080/travel/

# 前端（另开终端）
cd frontend && npm run dev   # http://localhost:5173/travel/，/travel/api 代理到后端 8080
```

- 前端 base 与后端 context-path 均为 `/travel`。
- README 提到的 `dev.bat` 当前不存在（只有 build-vue.bat / quick-check.bat / test-configs.bat）。
- 前端打包产物需同步到 `src/main/resources/static/`（build-vue.bat 完成）。

### API Key 从环境变量加载（重要）

三个第三方 key **不再硬编码在代码/配置里**，统一从环境变量读取（`application.yml` 用 `${ENV:}` 占位，`DataMaintenanceUtils` 用 `System.getenv()`），未配置时对应功能优雅降级（AI 返回兜底文案、天气/地图返回 null）：

| 环境变量 | 用途 | 未配置时 |
|---|---|---|
| `DEEPSEEK_API_KEY` | AI 行程规划 / 智能问答 | 问答返回兜底文案，行程建议为空 |
| `QWEATHER_API_KEY` | 和风天气（实时天气） | 天气显示"无法获取" |
| `AMAP_API_KEY` | 高德地图（坐标/驾车路径） | 路线距离/时长缺省 |

启动后端时这样传（Windows Git Bash）：
```bash
DEEPSEEK_API_KEY=xxx QWEATHER_API_KEY=yyy AMAP_API_KEY=zzz java -jar target/xjredtravel-springboot-1.0.0.jar
```
- **可靠的后台重启方式（已验证）**：从自动化 shell 用 `nohup ... &` 起后端，父 shell 退出后 java 可能被连带杀掉（2026-08-22 实测）。改用 PowerShell `Start-Process` 真正脱离：
  ```powershell
  $env:DEEPSEEK_API_KEY='xxx'; $env:QWEATHER_API_KEY='yyy'; $env:AMAP_API_KEY='zzz'
  Start-Process java -ArgumentList '-jar','target/xjredtravel-springboot-1.0.0.jar' -WorkingDirectory '<项目目录>' -RedirectStandardOutput backend.log -RedirectStandardError backend.err.log -WindowStyle Hidden -PassThru
  ```
  重启三步：先 `taskkill //PID <旧PID> //F`（旧 jar 被进程锁住时 `mvn package` 的 repackage 会报 Unable to rename，必须先停进程再打包）→ `mvn -DskipTests package` → 上面的 Start-Process。
- Docker 部署在 `.env` 中配置同名变量（见 `.env.example`）。当前使用的 DeepSeek key 已验证可用（AI 问答返回正常）。

## 关键模块与文件索引

**前端（frontend/src）**
- 路由：`router/index.js`（含认证守卫 requiresAuth/requiresAdmin）
- 多语言：`i18n/{zh,en,ug,ru}.js` + `i18n/index.js`（supportedLocales 单一来源）；切换存 localStorage `xjred_locale`
- 视图：views/Home、Landmarks、LandmarkDetail、History、AR（Three.js+WebXR）、CustomRoute（拖拽选地标）、RouteDetail（AI 行程/天气）、QA（答题+AI问答）、Login、Profile、About（文创盲盒）、admin/*（8 个管理页）

**后端（src/main/java/com/aveline）**
- AI：`service/AIService.java`（DeepSeek；行程建议 + "棉棉籽籽"问答两个场景，异常兜底）
- 知识库：`service/KnowledgeBaseService.java`（docs/ 下 3 份 md，520 字符/块、80 重叠，标题+正文打分检索）
- 问答接口：`controller/api/MascotQaApiController.java`（top-K=6 → RAG → references 溯源；无检索结果走 llm_fallback）
- 路线生成：`controller/api/RoutesApiController.java`（distances.json + 天气 + DeepSeek 生成按天行程）
- 天气/地图：`service/WeatherService.java`（pinyin4j）、`service/MapService.java`（高德）
- 多语言解析：`util/Lang.java`（枚举 ZH/EN/UG/RU）、`util/LocaleResolver.java`（JSON 列取语言，缺省回退 zh）
- 数据：`service/DataImportExportService.java`（启动建管理员+导入地标/题库）、`DataMaintenanceUtils.java`（97 地标补全区域/拼音/坐标/天气ID）
- 权限：`security/AdminAuthInterceptor.java` + `config/AdminWebConfig.java`（拦截 /api/admin/**）

**数据文件（src/main/resources/data）**
- `landmarks-list.json` 96 条（zh/en/ug 三语）、`landmarks-detail.json` 97 键（无 site_47）
- `history-events.json` 23 条（1933→2025）、`qa.json` 235 条、`quiz.json` 235 条（单选218/填空16/多选1）
- `distances.json` 18 对地标距离/时长/交通；`red_landmarks.js` 为文旅部名录早期静态数据
- 知识库语料：`docs/*.md` 约 56 万字

## 数据/规则要点

- 答题：随机 5 题/次，题型单选/多选/填空，答对 +5 分、日上限 50（`QuizApiController`）
- 评价：登录后可写，一人一景一次；点击有埋点（click_records）
- 用户：手机号登录，密码 SHA-256，角色 USER/ADMIN；管理员密码默认 123456（可配）
- 项目名可按语言动态配置（system_config.project_name）

## 数据工程脚本（仓库根目录/上级目录）

- `knowledge_extractor.py`：LLM（DeepSeek/OpenAI）结构化知识抽取（历史事件/人物/问答/题库）
- `merge_descriptions.js`：从红色旅游指南 md 解析景点描述；`sync_ug.js`：修维吾尔语文本
- `import_landmarks.py`（在 `../` 即 zjl 根目录）：Excel 三语 → MySQL JSON 列 upsert
- `../建库.sql` / `../建库_内容数据.sql`：建表与内容数据备份

## 媒体资源组织（images / models / videos）

**统一放在 `frontend/public/` 下（已 gitignore，提交不包含）：**

| 资源 | 位置 | 运行时 URL（dev=5173，prod=8080） |
|---|---|---|
| 地标照片（97 个景点） | `frontend/public/images/{DBfolder}/{DBfolder}_N.png`（源数据 `../images/sites/`） | `/travel/images/{DBfolder}/{DBfolder}_N.png` |
| 主题背景图 | `frontend/public/images/棉棉籽籽主题背景图.jpg` | `/travel/images/棉棉籽籽主题背景图.jpg` |
| AR 3D 模型 | `frontend/public/models/*.glb` | `/travel/models/工农红军.glb` 等 |
| 导览视频 | `frontend/public/videos/v1.mp4` | `/travel/videos/v1.mp4` |
| 未来 360° 全景 | `frontend/public/images/ar1~3.jpg` | `/travel/images/ar1.jpg`（AR.vue 中已注释引用） |

- **地标照片命名约定（重要）**：前端多处硬编码 `/images/{folder}/{folder}_N.png` 兜底（Home/Landmarks/LandmarkDetail），文件夹名、图片名前缀**必须与 DB `landmarks.folder` 逐字一致**。源数据在 `../images/sites/`（即 zjl/images/sites/），已用 `rename_sites_folders.py` + `normalize_sites_images.py` 统一：文件夹按 DB 改名、图片统一 `{名}_N.png` 且转成真实 PNG。**新增照片流程**：图片放入 `frontend/public/images/{DBfolder}/{DBfolder}_N.png`（并同步到源目录），无需改代码。目前 93/96 个景点有图；叶城/若羌/霍尔果斯 3 个无真图会破图（用户选择不加占位）。
- **⚠️ 两个历史遗留陷阱**：① 文件夹/文件名与 DB folder 的字符差异（`・`U+30FB vs `·`U+00B7、全角引号/空格、多余地市前缀）会导致 URL 404，需以 DB 为准改名；② 早前误把 `zjl/images/sites` 当空文件夹漏迁，实际它含全部 97 个景点图。
- **DB 图片记录**：`landmark_images` 表存 7 个地标的封面/画廊 URL（site_02/11/18/29/80/85/97，扁平 `短名{N}.jpg`），其余 89 个地标靠前端 `_N.png` 兜底（文件已在 frontend/public/images）。地标导入只在表空时运行（`bootstrap()`），改动图片后需手动改 `landmark_images` 或清表重建。
- **IP 素材已就位**：吉祥物 `棉棉1.png`、`籽籽1.png`（History/QA 页）与盲盒 `棉棉籽籽1-4.png`、`棉棉1-6.png`、`籽籽1-6.png`（About 页）已放入 `frontend/public/images/`。⚠️ 文件名与前端原有约定不一致，已改前端对齐（About.vue 盲盒 filePrefix 去掉"盲盒"字样、History.vue/QA.vue 吉祥物 `.jpg`→`.png`），改回文件名时需同步改回前端。

## ⚠️ 注意事项

- API Key 已改为环境变量加载（见上），DeepSeek key 已更换且当前运行进程验证可用；`application.yml` 中管理员默认密码 `123456`、MySQL root/root 亦属敏感配置，答辩/上线前处理。**重启后端时必须带上三个环境变量**（启动命令样例见上文「API Key 从环境变量加载」），否则 AI/天气/地图降级。
- **和风天气 geo 路径陷阱**：`WeatherService` 的 geo 查询在自定义域名（`*.re.qweatherapi.com`，如 `nc7fbyx55w.re.qweatherapi.com`）下必须用 `/geo/v2/city/lookup`（不是官方文档的 `/v2/city/lookup`，后者返回 404）；备用域名 `geoapi.qweather.com` 才用 `/v2/city/lookup`。已配 `ResponseErrorHandler` 记录真实状态码/响应体。当前 key/host 已验证可用（key 长度 32，host=`nc7fbyx55w.re.qweatherapi.com`）。
- **主题背景图 CSS 前缀**：Home.vue / Login.vue 的 CSS `url()` 必须写 `/travel/images/棉棉籽籽主题背景图.jpg`（应用跑在 `/travel` 下，根路径 `/images/...` 会 404；JS 里 `imageBase + '/images/...'` 已有前缀）。
- **WebConfig 资源映射陷阱**：应用 context-path=`/travel`，Tomcat 剥掉前缀后 Spring 看到的路径不带 `/travel`，因此资源 handler 必须同时注册「无前缀 + 带前缀」两种模式（assets/images/models/videos/fonts 均已如此；只写 `/travel/xxx/**` 会导致 404/500）。
- **静态资源不存在返回 404**：`GlobalExceptionHandler` 已将 `NoResourceFoundException` 映射为 404（原来 500）。
- `LocaleResolver` 兜底中文：内容数据以中/维/英为主，俄文缺失字段回退中文（文档表述需严谨）。
- AR/VR 为 BETA：Three.js 模型预览 + WebXR（VRButton），360° 全景/扫码 AR 尚未上线。

## Git / 版本控制（2026-08-22 更新）

- **两个远端**：`github`（`https://github.com/nnAveline/RedTravelProject.git`，完整 7 条历史，字体走 LFS）、`gitee`（`https://gitee.com/wu-qiong1024/red-tourism-platform.git`，单提交快照，无 LFS）。本地 `master` 上游 = `github/master`；提交 hash 两边不同（github=`fc0277b`，gitee=`4ee5386`）。
- **码云免费版不支持 Git LFS**：`.gitattributes` 把 `*.ttf/*.woff/*.woff2` 挂了 LFS，直接推 Gitee 报 `lfs batch error: LFS only supported repository in paid or trial enterprise`。因此 **Gitee 只收"无 LFS 单提交快照"**（167 文件，排除 `.idea/` 与 `*.bak`）。新增/改动带 LFS 的文件后不要推 Gitee（除非先重建快照）。
- ⚠️ **`git switch --orphan <分支>` 会清空工作区**（git-for-windows 实测 2026-08-22：孤儿分支无 HEAD，git 删掉了不在空树里的所有文件）。要做"单提交快照"，用「临时 `git clone` → 删 `.git` → `git init` → 去掉 `.gitattributes` 的 LFS 行 → `add`/`commit` → push」的方式，**勿用 orphan 切换**。文件全在 git 里，`git reset --hard master` 可完整恢复。
- 媒体/构建产物均被 `.gitignore` 排除，不入库。
- **推 Gitee 一条命令搞定**：`bash push_gitee.sh`（可选带提交信息参数）。脚本自动完成「临时克隆 → 删 .git → 重 init → 去 .gitattributes 的 LFS 行 → 单提交 → push」，默认提交信息 `丝路红笺 RedTravelProject 快照 <日期>`，推送前需确认（因新快照与旧快照无共同祖先，会 **force 覆盖** Gitee 现有快照，符合"只存当前快照"的设定）；只推 Gitee，本地 master 和 GitHub 不动。注意：快照只含**已提交**内容，有未提交改动时脚本会提醒先 commit。
