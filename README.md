# 基于YOLOv8的药丸缺陷检测系统

基于 YOLO26 的药丸缺陷检测与质量管理系统，支持图像/视频实时检测、LLM 智能分析、数据统计看板和库存管理。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 4.0.5 |
| 后端语言 | Java | 17 |
| 构建工具 | Maven | wrapper |
| ORM | MyBatis + PageHelper | 4.0.1 |
| 数据库 | MySQL | 8.0 |
| 鉴权 | JWT | jjwt 0.9.1 |
| 前端框架 | Vue 3 (Composition API) | 3.2.13 |
| UI 库 | Element Plus | 2.13.6 |
| 图表 | ECharts | 6.0.0 |
| 检测服务 | FastAPI + Ultralytics YOLOv8 | Python |
| LLM | 通义千问 (DashScope) | qwen3.6-plus |

## 快速开始

### 1. 环境要求

- **JDK 17** 或更高
- **Maven 3.8+**（或用项目自带的 `mvnw`）
- **Node.js 18+** + **Yarn**
- **MySQL 8.0**
- **Python 3.10+**

### 2. 导入数据库

```bash
# 连接 MySQL（修改为你的 root 密码）
mysql -u root -p < pill_detection_db.sql
```

默认创建数据库 `pill_detection_db`，包含用户、检测记录、统计、库存、聊天记录 5 张表，并带有示例数据。

### 3. 配置后端

编辑 `behindEnd/src/main/resources/application.yml`，修改以下配置：

```yaml
spring:
  datasource:
    druid:
      url: jdbc:mysql://localhost:3306/pill_detection_db
      username: root
      password: 你的MySQL密码        # ← 修改这里

qut:
  alioss:
    access-key-id: 你的OSS_ACCESS_KEY   # ← 需要阿里云 OSS（图片存储）
    access-key-secret: 你的OSS_SECRET
    bucket-name: your-bucket
    endpoint: https://oss-cn-beijing.aliyuncs.com

ai:
  model:
    api-key: 你的DashScope_API_KEY    # ← LLM 聊天功能需要
```

> 如果不需要 OSS 上传和 AI 聊天功能，可以暂时不修改 OSS 和 AI 配置，但文件上传功能会报错。

### 4. 启动后端

```bash
cd behindEnd

# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

后端运行在 **http://localhost:8080**。

### 5. 启动前端

```bash
cd front

# 安装依赖（首次运行）
yarn install

# 启动开发服务器
yarn serve
```

前端运行在 **http://localhost:8081**（Vue CLI 默认，具体看终端输出）。

### 6. 启动 YOLO 检测服务（图像/视频检测需要）

训练好的检测模型已放在 `models/best.pt`，启动前先安装 Python 依赖：

```bash
pip install -r requirements.txt

# 启动检测服务
python yolo_serve.py
```

检测服务运行在 **http://localhost:8888**。

### 7. 访问系统

浏览器打开前端地址（默认 `http://localhost:8081`），使用以下账号登录：

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | 123456 |
| 普通用户 | user | 123456 |

## 项目结构

```
├── behindEnd/             # Spring Boot 后端（端口 8080）
│   └── src/main/java/qut/behindend/
│       ├── controller/    # REST 接口
│       ├── service/       # 业务逻辑
│       ├── mapper/        # MyBatis 数据访问
│       └── config/        # 配置类（CORS、OSS、JWT）
├── front/                 # Vue 3 前端（端口 8081）
│   └── src/
│       ├── views/         # 页面组件
│       ├── api/           # API 封装
│       ├── router/        # 路由配置
│       └── utils/         # 工具函数
├── pill_detection_db.sql  # 数据库初始化脚本
├── yolo_serve.py          # YOLO 检测微服务（端口 8888）
├── models/                # 训练好的检测模型（best.pt）
└── requirements.txt       # 检测服务 Python 依赖
```

## 功能模块

| 模块 | 路径 | 说明 |
|------|------|------|
| 登录 | `/login` | JWT 鉴权，admin/user 两种角色 |
| 图像检测 | `/image-detection` | 上传药丸图片，YOLO 检测 6 类缺陷 |
| 视频检测 | `/video-detection` | 实时视频流缺陷检测 |
| AI 分析 | `/llm-reserve` | 通义千问智能分析检测结果 |
| 检测记录 | `/record-list` | 分页查询历史检测记录 |
| 数据统计 | `/data-statistics` | ECharts 每日质量趋势看板 |
| 库存管理 | `/inventory-manage` | 药品库存 CRUD |
| 用户管理 | `/user-manage` | 用户增删改查（管理员） |
