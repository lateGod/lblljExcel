# 后端服务 - 用户认证系统

基于 Spring Boot + JWT 的用户认证后端服务。

## 技术栈

- Java 8
- Spring Boot 2.7.0
- Spring Security
- JWT (jjwt 0.9.1)
- SQLite
- JPA/Hibernate

## 项目结构

```
backend/
└── src/main/
    ├── java/com/example/auth/
    │   ├── AuthApplication.java          # 启动类
    │   ├── config/
    │   │   ├── SecurityConfig.java       # Spring Security 配置
    │   │   └── SQLiteDialect.java        # SQLite 方言
    │   ├── controller/
    │   │   ├── AuthController.java       # 认证控制器
    │   │   └── UserController.java       # 用户控制器
    │   ├── model/
    │   │   └── User.java                 # 用户实体
    │   ├── repository/
    │   │   └── UserRepository.java       # 用户数据访问
    │   ├── security/
    │   │   ├── JwtUtils.java             # JWT 工具类
    │   │   ├── JwtAuthenticationFilter.java  # JWT 过滤器
    │   │   └── UserDetailsServiceImpl.java   # 用户详情服务
    │   └── service/
    │       └── AuthService.java          # 认证业务逻辑
    └── resources/
        └── application.properties        # 配置文件
```

## 快速开始

### 环境要求

- JDK 8+
- Maven 3.6+

### 运行

```bash
cd backend
mvn spring-boot:run
```

服务将在 `http://localhost:8080` 启动。

### 构建

```bash
mvn clean package
java -jar target/auth-backend-0.0.1-SNAPSHOT.jar
```

## API 接口

### 认证接口（无需认证）

#### 用户注册
```
POST /api/auth/register
Content-Type: application/json

{
  "username": "user123",
  "password": "password123",
  "email": "user@example.com"
}
```

响应：
```json
{
  "message": "User registered successfully",
  "token": "eyJhbGci...",
  "username": "user123"
}
```

#### 用户登录
```
POST /api/auth/login
Content-Type: application/json

{
  "username": "user123",
  "password": "password123"
}
```

响应：
```json
{
  "token": "eyJhbGci...",
  "username": "user123",
  "message": "Login successful"
}
```

### 受保护接口（需要 JWT Token）

在请求头中添加 Authorization：
```
Authorization: Bearer <your-jwt-token>
```

#### 测试接口
```
GET /api/hello
```

响应：
```json
{
  "message": "Hello! You are authenticated."
}
```

#### 管理员接口
```
GET /api/admin
```

响应：
```json
{
  "message": "Hello Admin! You have admin access."
}
```

## 配置

配置文件位于 `src/main/resources/application.properties`：

| 配置项 | 默认值 | 说明 |
|---|---|---|
| `server.port` | 8080 | 服务端口 |
| `spring.datasource.url` | jdbc:sqlite:auth.db | 数据库连接 |
| `app.jwt.secret` | MySecretKey... | JWT 密钥 |
| `app.jwt.expiration` | 86400000 | Token 过期时间（毫秒） |
| `app.cors.allowed-origins` | http://localhost:5173 | 允许的前端域名 |

## 安全机制

- **密码加密**: BCrypt 强哈希
- **认证方式**: JWT Token（无状态）
- **Token 有效期**: 24 小时
- **跨域配置**: 仅允许指定域名

## 数据库

使用 SQLite 轻量级数据库，数据存储在 `auth.db` 文件中（自动创建）。

用户表结构：
| 字段 | 类型 | 说明 |
|---|---|---|
| id | INTEGER | 主键，自增 |
| username | VARCHAR(50) | 用户名，唯一 |
| password | VARCHAR(100) | 密码（BCrypt 加密） |
| email | VARCHAR(100) | 邮箱，唯一 |
| role | VARCHAR | 角色（默认 USER） |
