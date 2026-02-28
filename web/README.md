# Cook Web

家庭食材管理前端，技术栈：
- Vue 3
- Naive UI
- Pinia
- Vue Router
- Vite + TypeScript

## 本地启动

1. 安装依赖

```bash
npm install
```

2. 配置环境变量

```bash
cp .env.example .env
```

3. 启动开发服务

```bash
npm run dev
```

默认地址：`http://localhost:5173`

## 构建

```bash
npm run build
```

## 页面说明

- `/login`：注册/登录
- `/ingredients`：冰箱食材列表管理（增删改查）
- `/ai/analyze`：拍照识别食材和保质期
- `/ai/recipes`：基于库存推荐菜谱
