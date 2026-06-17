# 疆红数创 - Vue 前端

Vue 3 + Vite + Vue Router，对接 Spring Boot REST API。

## 开发（改完即看，无需 build-vue.bat）

**方式一：项目根目录双击 `dev.bat`**  
会启动前端开发服务器。**请在本机浏览器（Chrome / Edge）中打开** **http://localhost:5173/travel/** 。  
若出现「Content unavailable. Resource was not cached」：多为 IDE 内置预览限制，请改用系统浏览器打开上述地址，或清除该站点缓存后重试。修改 Vue 代码保存后，页面会自动刷新。

**方式二：命令行**

```bash
cd frontend
npm install
npm run dev
```

前端: http://localhost:5173/travel/  
请同时启动后端（在 IDE 中运行 `XjRedTravelApplication` 或项目根目录执行 `mvn spring-boot:run`，端口 8080）。Vite 只把 `/travel/api` 代理到后端，页面和资源由 Vite 提供，改代码保存后自动刷新，**不用 build**。

## 构建并接入 Spring Boot

**方式一：使用项目根目录脚本（推荐）**

```bash
# 在项目根目录执行
build-vue.bat
```

**方式二：手动构建并复制**

```bash
cd frontend
npm run build
```

然后将 `frontend/dist/index.html` 复制到 `src/main/resources/static/`，  
将 `frontend/dist/assets/*` 复制到 `src/main/resources/static/assets/`。

启动 Spring Boot 后访问: http://localhost:8080/travel/

**本地预览构建结果**：在 `frontend` 目录先执行 `npm run build`，再执行 `npm run preview`，浏览器会打开 `http://localhost:4173/travel/`。若手动打开请务必访问带 `/travel/` 的地址，否则资源会 404。

## 路由与 API

- **路由**：`/`、`/landmarks`、`/landmarks/:id`、`/history`、`/ar`、`/routes`、`/routes/:id`、`/qa`、`/about`、`/login`
- **API 模块**：`src/api/` 下 `landmarks.js`、`history.js`、`qa.js`、`quiz.js`、`routes.js`，统一从 `api/index.js` 导出。已实现与规划中接口见 [docs/API.md](../docs/API.md)。
- **项目介绍与需补充内容**：见 [docs/项目介绍.md](../docs/项目介绍.md)。
