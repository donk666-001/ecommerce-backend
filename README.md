# 智慧养生平台 · 微服务后端

基于 Spring Cloud 的电商级微服务后端，涵盖用户、商品、订单、支付、AI 助手、内容、社区、专家咨询等核心模块。

---

## 技术栈

| 层次 | 技术 |
|------|------|
| 语言 | Java 25 |
| 核心框架 | Spring Boot 4.0.6 |
| 微服务 | Spring Cloud 2025.1.1 · Spring Cloud Alibaba 2025.1.0.0 |
| 服务注册/配置 | Nacos 2.x |
| ORM | MyBatis-Plus 3.5.16 + JPA（双轨模式） |
| 网关 | Spring Cloud Gateway（WebFlux） |
| 认证 | JWT（网关统一验证） |
| AI | Spring AI 2.0.0-M6 · DeepSeek |
| 接口文档 | SpringDoc OpenAPI 3（Swagger UI） |
| 数据库 | MySQL（端口 3307） |
| 分布式事务 | Seata |

---

## 模块结构

```
e-commerce/
├── ec-common/              # 公共模块
│   ├── ec-common-core      # 统一响应、异常、枚举、工具类
│   ├── ec-common-security  # 网关鉴权过滤器
│   ├── ec-common-mybatis   # MyBatis-Plus 自动填充配置
│   └── ec-common-feign     # Feign 公共配置
│
├── ec-api/                 # 服务间 Feign 契约（接口 + DTO）
│   ├── ec-api-order
│   ├── ec-api-payment
│   └── ec-api-product
│
├── ec-gateway/             # API 网关（端口 9090）
│   └── JWT 验证 · 路由转发 · HTTPS
│
└── ec-services/            # 业务服务
    ├── ec-user        8082  # 用户认证、注册、登录、角色
    ├── ec-content     8083  # 内容管理
    ├── ec-product     8084  # 商品管理
    ├── ec-order       8085  # 订单管理
    ├── ec-payment     8086  # 支付
    ├── ec-ai          8087  # AI 助手（DeepSeek + STOMP 流式聊天）
    ├── ec-notification 8088 # 消息通知
    ├── ec-expert            # 专家服务（认证、主页）
    ├── ec-consult           # 在线咨询
    ├── ec-circle            # 健康圈社区
    └── ec-community         # 社区
```

---

## 端口一览

| 服务 | 端口 |
|------|------|
| API 网关 | 9090 |
| ec-user | 8082 |
| ec-content | 8083 |
| ec-product | 8084 |
| ec-order | 8085 |
| ec-payment | 8086 |
| ec-ai | 8087 |
| ec-notification | 8088 |
| Nacos | 8848 |
| MySQL | 3307 |

---

## 认证架构

```
客户端  →  网关(9090)  →  JWT 验证  →  业务服务
                              ↑
                    /internal/** 仅供内部 Feign 调用
                    登录/注册/刷新 Token 由 ec-user 处理
```

- 所有请求经网关统一校验 JWT，业务服务无需重复验证。
- `/internal/**` 路径网关不对外暴露，仅用于服务间调用。

---

## 快速启动

### 前置依赖

- JDK 25+
- Maven 3.9+
- MySQL（端口 3307）
- Nacos 2.x（端口 8848）

### 步骤

```bash
# 1. 克隆项目
git clone https://github.com/donk666-001/ecommerce-backend.git
cd ecommerce-backend

# 2. 编译公共模块
mvn install -pl ec-common -am

# 3. 启动 Nacos（确保已运行）

# 4. 按顺序启动服务
#    建议顺序：ec-user → ec-product → ec-order → ec-payment → ec-ai → ec-gateway

# 5. 访问 Swagger 文档（以 ec-user 为例）
#    http://localhost:8082/swagger-ui.html
```

### 环境变量

| 变量 | 说明 |
|------|------|
| `DEEPSEEK_API_KEY` | DeepSeek AI 接口密钥（ec-ai 服务必需） |

---

## 统一响应格式

```json
{
  "code": 200,
  "data": {},
  "message": "success"
}
```

错误响应同结构，`code` 对应 HTTP 状态码，`data` 为 `null`。

---

## 分支说明

| 分支 | 说明 |
|------|------|
| `main` | 稳定版本 |
| `dev` | 开发分支 |
