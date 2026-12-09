# 药片外观缺陷检测系统

这个毕业设计原型把 YOLO 图像与视频推理、检测记录、库存管理和质量统计放在同一个 Web 界面中。前端使用 Vue 3，业务后端使用 Spring Boot，推理服务由 FastAPI 和 Ultralytics YOLO 提供。可选的问答功能使用通义千问。

| 路径 | 用途 |
| --- | --- |
| [`front/`](front) | 检测、记录、统计、库存和用户管理界面 |
| [`behindEnd/`](behindEnd) | 业务 API、JWT 登录、MySQL 数据访问和云服务接入 |
| [`yolo_serve.py`](yolo_serve.py) | 图像、视频和摄像头流的模型推理 |
| [`pill_detection_db.sql`](pill_detection_db.sql) | MySQL 建库和建表脚本 |

## 本地运行

准备 JDK 17、Maven 3.9、Node.js 22、MySQL 8 和 Python 3.11。以下命令以 PowerShell 为例。

### 初始化数据库

用本地 MySQL 管理账号打开客户端，导入项目根目录的建表脚本。在 MySQL 客户端中将路径替换为实际位置。

```sql
SOURCE D:/path/to/pill_detection_db.sql
```

首次登录需要创建自己的管理员。下面的 Python 命令从交互式输入读取密码并计算系统当前使用的哈希。然后在 MySQL 中把 `<local-password-hash>` 换成该命令的输出。

```powershell
python -c "from getpass import getpass; from hashlib import md5; print(md5(getpass('Admin password: ').encode('utf-8')).hexdigest())"
```

```sql
USE pill_detection_db;
INSERT INTO sys_user (username, password, role, status)
VALUES ('admin', '<local-password-hash>', 'admin', 1);
```

### 启动业务后端

在运行后端的终端设置数据库和 JWT 配置。两套 JWT 密钥可用 Python 分别随机生成。

```powershell
$env:DB_USERNAME = '<local-mysql-user>'
$env:DB_PASSWORD = '<local-mysql-password>'
$env:JWT_ADMIN_SECRET = (python -c "import secrets; print(secrets.token_urlsafe(48))")
$env:JWT_USER_SECRET = (python -c "import secrets; print(secrets.token_urlsafe(48))")
Set-Location behindEnd
mvn spring-boot:run
```

后端监听 `localhost:8080`。如需覆盖默认数据库地址，设置 `DB_URL`。用到 OSS 上传时，设置 `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET`、`OSS_BUCKET_NAME` 和 `OSS_ENDPOINT`。端点填不带协议的域名。启用千问功能时，另外设置 `DASHSCOPE_API_KEY`。

### 启动前端

从项目根目录在另一个终端运行，然后打开前端页面，使用刚创建的管理员账号登录。

```powershell
Set-Location front
npm ci
npm run serve -- --port 8081
```

[打开本地前端](http://localhost:8081)

### 启动推理服务

推理需要自己准备与项目缺陷类别匹配、且可合法使用的 Ultralytics 模型权重。默认读取 `models/best.pt`，也可用 `YOLO_MODEL_PATH` 指定权重文件。公开版提供代码和空库结构。

```powershell
python -m pip install -r requirements.txt
$env:YOLO_MODEL_PATH = 'D:/path/to/your-weights.pt'
python yolo_serve.py
```

推理服务的端口为 `8888`。
