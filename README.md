# 全栈认证项目

一个使用 Vue 3 + Java Spring Boot + JWT 的全栈用户认证项目。

## 技术栈

### 前端
- Vue 3 + TypeScript
- Vite
- Vue Router
- Axios

### 后端
- Java 8
- Spring Boot 2.7.0
- Spring Security
- JWT (jjwt)
- SQLite
- JPA/Hibernate

## 项目结构

```
wechatDownload/
├── frontend/           # Vue 前端项目
│   ├── src/
│   │   ├── router/     # 路由配置
│   │   ├── services/   # API 服务
│   │   └── views/      # 页面组件
│   └── ...
└── backend/            # Java 后端项目
    └── src/
        └── main/
            ├── java/com/example/auth/
            │   ├── config/      # 配置类
            │   ├── controller/  # 控制器
            │   ├── model/       # 数据模型
            │   ├── repository/  # 数据访问层
            │   ├── security/    # 安全相关
            │   └── service/     # 业务逻辑层
            └── resources/
                └── application.properties
```

## 快速开始

### 后端启动

1. 确保已安装 Java 8+ 和 Maven
2. 进入后端目录：
   ```bash
   cd backend
   ```
3. 构建并运行：
   ```bash
   mvn spring-boot:run
   ```
4. 后端将在 `http://localhost:8080` 启动

### 前端启动

1. 确保已安装 Node.js 16+
2. 进入前端目录：
   ```bash
   cd frontend
   ```
3. 安装依赖（如果还没安装）：
   ```bash
   npm install
   ```
4. 启动开发服务器：
   ```bash
   npm run dev
   ```
5. 前端将在 `http://localhost:5173` 启动

## API 接口

### 认证接口
- `POST /api/auth/register` - 用户注册
  ```json
  {
    "username": "user123",
    "password": "password123",
    "email": "user@example.com"
  }
  ```

- `POST /api/auth/login` - 用户登录
  ```json
  {
    "username": "user123",
    "password": "password123"
  }
  ```

### 受保护接口
- `GET /api/hello` - 需要认证
- `GET /api/admin` - 需要管理员权限

## 功能特性

- [x] 用户注册
- [x] 用户登录
- [x] JWT Token 认证
- [x] 路由守卫
- [x] 请求拦截器
- [x] SQLite 数据库
- [x] 密码加密 (BCrypt)
- [x] CORS 配置
