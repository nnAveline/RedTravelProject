# 静态资源（原 backend src/main/resources/static 下的内容）

此处为**唯一来源**，构建时会被复制到 `dist/`，再通过 `build-vue.bat` 同步到后端 `static`。

- **images/** - 图片
- **models/** - 3D 模型（如 .fbx）
- **videos/** - 视频
- **js/** - 静态脚本（如 red_landmarks.js）

开发时由 Vite 从项目根提供；生产构建后由后端从 `/travel/images|models|videos|js` 提供。
