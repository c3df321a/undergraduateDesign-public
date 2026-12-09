# 基于 YOLO 的药丸缺陷检测系统

一个面向药丸外观质检的毕业设计项目。系统支持图片、视频和摄像头流检测，可查询检测记录、查看质量统计、管理库存，并通过通义千问分析检测结果。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 前端 | Vue 3、Element Plus、ECharts |
| 业务后端 | Java 17、Spring Boot 4.0.5、MyBatis、PageHelper、JWT |
| 数据与文件 | MySQL 8.0、阿里云 OSS |
| 检测服务 | Python、FastAPI、Ultralytics YOLO、OpenCV |
| 大模型 | 阿里云百炼（DashScope）、通义千问 |

## 快速开始

### 1. 准备运行环境

安装 JDK 17、Maven 3.9、Node.js 22、MySQL 8.0 和 Python 3.11，然后克隆仓库。

```bash
git clone https://github.com/c3df321a/undergraduateDesign-public.git
cd undergraduateDesign-public
```

### 2. 初始化数据库和登录账号

用具备建库权限的 MySQL 账号连接本机数据库。在 MySQL 客户端中运行下面的命令，把路径改成实际位置。脚本会创建 `pill_detection_db` 和业务表。

```sql
SOURCE D:/path/to/pill_detection_db.sql
```

首次运行时需要自行创建 Web 管理员账号。先在终端执行下面的命令并输入你为该账号设置的密码，再把命令输出的哈希填入 SQL。macOS 或 Linux 上如果命令名是 `python3`，将 `python` 换成 `python3`。

```bash
python -c "from getpass import getpass; from hashlib import md5; print(md5(getpass('Admin password: ').encode('utf-8')).hexdigest())"
```

```sql
USE pill_detection_db;
INSERT INTO sys_user (username, password, role, status)
VALUES ('admin', '<替换为上一步输出的哈希>', 'admin', 1);
```

### 3. 配置和更换密钥

Spring Boot 启动时从环境变量读取配置。把下面示例中的占位文字换成自己的值，在**启动后端的同一个终端**设置。使用 IDE 启动时，在运行配置的环境变量中填写同名变量。环境变量对当前终端及其启动的进程生效。换终端后需重新设置。仓库中的 YAML 保留环境变量占位符。 [查看配置文件](behindEnd/src/main/resources/application.yml)

| 环境变量 | 填什么 |
| --- | --- |
| `DB_USERNAME`、`DB_PASSWORD` | 能访问 `pill_detection_db` 的 MySQL 用户和密码。网页使用第 2 步创建的账号登录。 |
| `DB_URL` | 可选的 JDBC 连接地址，默认连接本机 `localhost:3306/pill_detection_db`。 |
| `JWT_ADMIN_SECRET` | 自行生成的随机字符串，当前登录功能用它签发和校验 JWT。 |
| `JWT_USER_SECRET` | JWT 配置中的用户侧密钥字段，首次配置时另生成一份随机字符串。 |
| `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET` | 使用 OSS 上传时填写，取自同一对可访问目标 Bucket 的阿里云 RAM 用户 AccessKey。 |
| `OSS_BUCKET_NAME`、`OSS_ENDPOINT` | OSS 的 Bucket 名称和所在地域的 Endpoint。只填写 Endpoint 域名，例如 `oss-cn-hangzhou.aliyuncs.com`。 |
| `DASHSCOPE_API_KEY` | 使用 AI 分析时填写，从阿里云百炼控制台获取。项目当前调用中国内地 DashScope 接入地址，创建密钥时选择匹配的地域。 |

AccessKey 在阿里云访问控制（RAM）的用户凭据页创建。百炼 API Key 在对应地域的百炼控制台创建。 [创建 RAM AccessKey](https://help.aliyun.com/zh/ram/user-guide/create-an-accesskey-pair) · [获取百炼 API Key](https://help.aliyun.com/zh/model-studio/get-api-key)

首次配置 JWT 时，执行下面的命令两次，把两份输出分别填入对应变量。平时重启可继续使用原来的值。

```bash
python -c "import secrets; print(secrets.token_urlsafe(48))"
```

**Windows PowerShell**

```powershell
$env:DB_USERNAME = '<MySQL 用户名>'
$env:DB_PASSWORD = '<MySQL 密码>'
$env:JWT_ADMIN_SECRET = '<第一份随机密钥>'
$env:JWT_USER_SECRET = '<第二份随机密钥>'
# $env:DB_URL = 'jdbc:mysql://localhost:3306/pill_detection_db'

# 使用 OSS 上传时填写
# $env:OSS_ACCESS_KEY_ID = '<RAM AccessKey ID>'
# $env:OSS_ACCESS_KEY_SECRET = '<RAM AccessKey Secret>'
# $env:OSS_BUCKET_NAME = '<Bucket 名称>'
# $env:OSS_ENDPOINT = '<Endpoint 域名>'

# 使用 AI 分析时填写
# $env:DASHSCOPE_API_KEY = '<百炼 API Key>'
```

**macOS / Linux（Bash 或 Zsh）**

```bash
export DB_USERNAME='<MySQL 用户名>'
export DB_PASSWORD='<MySQL 密码>'
export JWT_ADMIN_SECRET='<第一份随机密钥>'
export JWT_USER_SECRET='<第二份随机密钥>'
# export DB_URL='jdbc:mysql://localhost:3306/pill_detection_db'

# 使用 OSS 上传时填写
# export OSS_ACCESS_KEY_ID='<RAM AccessKey ID>'
# export OSS_ACCESS_KEY_SECRET='<RAM AccessKey Secret>'
# export OSS_BUCKET_NAME='<Bucket 名称>'
# export OSS_ENDPOINT='<Endpoint 域名>'

# 使用 AI 分析时填写
# export DASHSCOPE_API_KEY='<百炼 API Key>'
```

启用可选功能时，去掉对应行开头的 `#` 并填入实际值。更换密钥时，更新对应的环境变量并重启后端。更改 MySQL 密码后同步更新 `DB_PASSWORD`。更换 OSS 凭据时同时更新 AccessKey ID 和 Secret。测试上传或 AI 分析正常后，可在对应控制台停用旧密钥。更换 `JWT_ADMIN_SECRET` 后，已有登录令牌会失效，用户需要重新登录。

### 4. 启动后端

在配置好环境变量的终端中，从项目根目录启动 Spring Boot，默认端口为 `8080`。

```bash
cd behindEnd
mvn spring-boot:run
```

### 5. 启动前端

在另一个终端中，从项目根目录启动前端。打开页面后，用第 2 步创建的管理员账号登录。 [打开本地前端](http://localhost:8081)

```bash
cd front
npm ci
npm run serve -- --port 8081
```

### 6. 启动 YOLO 检测服务

图像和视频检测需要自行准备与本项目缺陷类别匹配的 Ultralytics YOLO 权重。把权重放到项目根目录下的 `models/best.pt`，或设置 `YOLO_MODEL_PATH` 指向其他位置。然后在项目根目录启动服务，默认端口为 `8888`。

```bash
python -m pip install -r requirements.txt
python yolo_serve.py
```

## 项目结构

| 路径 | 说明 |
| --- | --- |
| [`behindEnd/`](behindEnd) | Spring Boot 业务 API、鉴权、MyBatis 数据访问和云服务配置 |
| [`front/`](front) | Vue 界面、路由和 API 封装 |
| [`yolo_serve.py`](yolo_serve.py) | FastAPI 检测服务，提供图像、视频和摄像头流推理 |
| [`pill_detection_db.sql`](pill_detection_db.sql) | 数据库初始化脚本，包含建库和建表语句 |
| [`requirements.txt`](requirements.txt) | 检测服务的 Python 依赖 |

## 功能模块

| 模块 | 页面路由 | 说明 |
| --- | --- | --- |
| 登录 | `/login` | 使用 Web 账号登录并获取 JWT |
| 图像检测 | `/image-detection` | 上传药丸图片，查看缺陷类别和检测框 |
| 视频检测 | `/video-detection` | 对视频和摄像头画面进行缺陷检测 |
| AI 分析 | `/llm-reserve` | 使用通义千问解读检测结果 |
| 检测记录 | `/record-list` | 分页查询已有检测记录 |
| 数据统计 | `/data-statistics` | 查看质量趋势和缺陷统计 |
| 库存管理 | `/inventory-manage` | 查看和维护药品库存 |
| 用户管理 | `/user-manage` | 创建和管理 Web 用户账号 |
