# Module 2 在线咨询聊天功能设计文档

> **日期**：2026-05-26
> **范围**：ec-consult REST 接口 + STOMP WebSocket、ec-ai DeepSeek 集成、前端 index.vue 真实对接
> **关联文档**：名医健康圈用户端后端开发设计文档.md §3.2 §4

---

## 1. 整体架构与数据流

```
前端 (Vue3 + @stomp/stompjs)
  │  ① POST /consult/sessions          → 创建/获取会话 + 历史消息
  │  ② STOMP connect ws://gw/ws/consult?token=jwt
  │  ③ SUBSCRIBE /topic/session.{sessionId}
  │  ④ SEND /app/consult.send          → 发文字消息
  │  ⑤ POST /consult/sessions/{id}/transfer   → 转人工
  │  ⑥ POST /consult/sessions/{id}/close      → 关闭会话
  │
网关 (ec-gateway:9090)
  │  ws 路由：Path=/ws/**  → lb:ws://ec-consult
  │  http 路由：Path=/consult/** → lb://ec-consult
  │
ec-consult (8090)
  │  收到用户消息 → 存 DB → 同步调 ec-ai → 存 AI 消息 → STOMP push
  │
ec-ai (8087)
  │  Spring AI ChatClient → DeepSeek API (OpenAI 兼容协议)
```

**核心约定：**
- 会话唯一键：`(userId, expertId)`，重复 POST 返回已有会话
- AI 调用：同步（用户消息入库 → 调 ec-ai → AI 消息入库 → STOMP 推送），MVP 不引入 MQ
- STOMP 帧格式：`{ event, sessionId, data, timestamp }`

---

## 2. ec-ai DeepSeek 集成

### 2.1 依赖

`ec-ai/pom.xml` 新增：
```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>
```

父 pom 引入 Spring AI BOM（`1.0.0`）。

### 2.2 配置（application.yaml）

```yaml
spring:
  ai:
    openai:
      base-url: https://api.deepseek.com
      api-key: ${DEEPSEEK_API_KEY}
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7
          max-tokens: 1024
```

### 2.3 接口实现变更

**`POST /internal/ai/chat`**（现有路径，内部改造）：
1. 将入参 `messages[]` 转为 Spring AI `Message` 列表（`UserMessage` / `AssistantMessage`）
2. 追加 system prompt：中医健康助手角色设定
3. `ChatClient.call(prompt)` 同步获取完整回复
4. 返回 `{ content, finishReason: "stop" }`

**`POST /internal/ai/summary`**（现有路径，内部改造）：
1. 构造 system prompt，要求模型输出固定 JSON 格式：
```
你是中医预问诊助手。根据以下对话历史，输出 JSON（不要其他内容）：
{"mainComplaint":"","courseOfDisease":"","symptoms":[],"trigger":"","riskLevel":"low|medium|high","suggestionDirection":""}
```
2. 调用 ChatClient，响应用 Jackson 反序列化为 `AiSummary` 对象
3. 若 JSON 解析失败，fallback 返回主诉=原始文本的兜底 AiSummary

**错误处理：**
- DeepSeek 超时（30s）→ 抛出异常，ec-consult 捕获后向会话推送 system 消息"AI 暂时不可用，请稍后重试"
- API Key 未配置 → Spring AI 启动时 fail-fast，日志明确报错

---

## 3. ec-consult REST 接口

### 3.1 网关路由

`ec-gateway/src/main/resources/application.yaml` 新增：
```yaml
- id: ec-consult
  uri: lb://ec-consult
  predicates:
    - Path=/consult/**
```

SecurityConfig 白名单：无（所有 `/consult/**` 需登录）。

### 3.2 Controller 路径前缀

`ConsultController`：`@RequestMapping("/consult")`

### 3.3 DTO / VO 类

| 类 | 位置 | 字段 |
|---|---|---|
| `CreateSessionRequest` | model/dto | `expertId: Long` |
| `SendMessageRequest` | model/dto | `content: String` |
| `ReviewRequest` | model/dto | `rating: Integer, tags: List<String>, comment: String` |
| `MessageVO` | model/vo | `id, senderType, contentType, content, createdAt` |
| `ExpertInfoVO` | model/vo | `id, name, avatar, roleLabel`（Feign 取专家信息后填充）|
| `SessionVO` | model/vo | `sessionId, status, expert: ExpertInfoVO, aiSummary, messages: List<MessageVO>` |
| `SessionListItemVO` | model/vo | `sessionId, expert, status, lastMessage, lastMessageAt` |

### 3.4 接口清单

#### POST /consult/sessions（创建/获取会话）

**Request body：** `{ "expertId": 101 }`

**逻辑：**
1. 取 `X-User-Id` header
2. 查 `(userId, expertId)` 是否已有会话
3. 不存在：Feign 调 `GET /internal/experts/{expertId}` 验证 `status=APPROVED`，创建会话（`status=AI_CHATTING`），插入 AI 欢迎消息
4. 存在：直接复用
5. 返回 SessionVO + 最近 50 条历史消息

**响应 data：**
```json
{
  "sessionId": 9012,
  "status": "AI_CHATTING",
  "expert": { "id": 101, "name": "张景行", "avatar": "https://...", "roleLabel": "执业医师" },
  "aiSummary": null,
  "messages": [ { "id": 88001, "senderType": "ai", "contentType": "text", "content": "你好…", "createdAt": "…" } ]
}
```

#### GET /consult/sessions（会话列表）

`?status=&page=1&pageSize=20`

返回当前用户的会话列表，按 `lastMessageAt DESC`。

#### GET /consult/sessions/{id}/messages（历史消息分页）

`?before=88000&pageSize=50`

`before` 为消息 id（取比此更早的消息）；空则从最新开始。

#### POST /consult/sessions/{id}/messages（HTTP 兜底发消息）

1. 入库用户消息
2. 同步调 ec-ai
3. 入库 AI 消息
4. STOMP push `/topic/session.{id}`
5. 响应 `{ messageId, createdAt, aiReplyPending: true }`

#### POST /consult/sessions/{id}/transfer（转人工）

**前置：** `status=AI_CHATTING`，userId 是本人。

**逻辑：**
1. 拉取会话全部消息，构造 messages 列表
2. Feign 调 `POST /internal/ai/summary` 生成 AiSummary
3. 将 AiSummary JSON 序列化为 content，插入 `contentType=ai_summary` 消息
4. session.status → `HUMAN_PENDING`，写 `aiSummary` 字段
5. Feign 调 ec-expert 取专家 userId → Feign 调 ec-notification 发 `consult.transfer_request` 通知

**响应 data：** `{ status: "HUMAN_PENDING", summary: AiSummary }`

#### POST /consult/sessions/{id}/close（关闭会话）

任一方可调，写 `closedBy / closedAt`，status → `CLOSED`。STOMP push `consult.closed` 事件。

#### POST /consult/sessions/{id}/review（提交评价）

**前置：** `status=CLOSED`，userId 是 session.userId，未评价过（consult_review UK）。

---

## 4. ec-consult STOMP WebSocket

### 4.1 依赖

`ec-consult/pom.xml` 新增：
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

### 4.2 WebSocketConfig

```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/consult")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
}
```

### 4.3 JWT 身份注入

`StompChannelInterceptor`（实现 `ChannelInterceptor`）：
- 拦截 `CONNECT` 帧，从 `StompHeaderAccessor` 取 `token` 参数
- 解析 JWT → 取 userId → 设为 `StompPrincipal`
- 后续 `@MessageMapping` 方法通过 `Principal` 参数获取 userId

### 4.4 消息处理器

`ConsultWsController`（`@Controller`）：

```java
@MessageMapping("consult.send")
public void handleSend(SendMessageRequest req, Principal principal) {
    // 1. 验证 userId 是会话成员
    // 2. 入库用户消息
    // 3. 调 AiServiceClient → DeepSeek
    // 4. 入库 AI 消息
    // 5. messagingTemplate.convertAndSend("/topic/session." + req.getSessionId(), frame)
}
```

### 4.5 STOMP 帧格式

服务端推送结构：
```json
{
  "event": "consult.ai_message",
  "sessionId": 9012,
  "data": {
    "message": {
      "id": 88003,
      "senderType": "ai",
      "contentType": "text",
      "content": "根据您描述的症状…",
      "createdAt": "2026-05-26T10:00:00+08:00"
    }
  },
  "timestamp": "2026-05-26T10:00:00+08:00"
}
```

### 4.6 网关 WebSocket 路由

```yaml
# ec-gateway/src/main/resources/application.yaml
- id: consult-ws
  uri: lb:ws://ec-consult
  predicates:
    - Path=/ws/consult/**
```

---

## 5. 前端改造

### 5.1 新增依赖

```
@stomp/stompjs   sockjs-client   @types/sockjs-client
```

### 5.2 新增文件

**`src/network/consult.ts`**
```ts
export const ApiConsult = {
  createSession: (expertId: number) =>
    GAxios.post('/consult/sessions', { expertId }),
  getMessages: (sessionId: number, before?: number) =>
    GAxios.get(`/consult/sessions/${sessionId}/messages`, { params: { before, pageSize: 50 } }),
  sendMessage: (sessionId: number, content: string) =>
    GAxios.post(`/consult/sessions/${sessionId}/messages`, { content }),
  transfer: (sessionId: number) =>
    GAxios.post(`/consult/sessions/${sessionId}/transfer`),
  close: (sessionId: number) =>
    GAxios.post(`/consult/sessions/${sessionId}/close`),
  review: (sessionId: number, body: ReviewRequest) =>
    GAxios.post(`/consult/sessions/${sessionId}/review`, body),
}
```

**`src/composables/useConsultSocket.ts`**
```ts
// 封装 STOMP 连接，暴露：
// connect(sessionId, token, onMessage): void
// send(sessionId, content): void
// disconnect(): void
// 订阅 /topic/session.{sessionId}，收帧后调 onMessage 回调
```

### 5.3 index.vue 关键改动

| 当前 mock | 替换为 |
|---|---|
| `startConsult(doc)` 只设 selectedExpert | 调 `ApiConsult.createSession` → 存 `sessionId` → 加载历史消息映射到 consultMessages → STOMP connect |
| `sendMessage()` setTimeout 假 AI | STOMP `send /app/consult.send` → 等待 `/topic/session.{id}` 推送 → append AI 消息 |
| `triggerHandoff()` setTimeout 假小结 | 调 `ApiConsult.transfer` → 从响应取真实 `aiSummary` → 渲染 |
| 硬编码 AI 小结 `<dl>` | 动态绑定 `aiSummary.mainComplaint` 等字段 |
| `resetConsult()` | 增加 STOMP disconnect + 清 `sessionId` |

### 5.4 消息类型映射

后端 `ConsultMessage.senderType` → 前端 `kind`：

| senderType | contentType | kind | tag |
|---|---|---|---|
| `ai` | `text` | `ai` | `AI · 回复` |
| `ai` | `ai_summary` | `summary` | — （特殊卡片渲染）|
| `user` | `text` | `me` | — |
| `system` | `system_event` | `sys` | — |
| `expert` | `text` | `expert` | — |

### 5.5 `src/network/index.ts` 导出

新增 `ApiConsult` 导出。

---

## 6. 实体与数据库

**ConsultSession / ConsultMessage / ConsultReview** 实体已存在，无需新增字段。

JPA `ddl-auto` 维持 `update`（表已存在，仅补缺失列）。

---

## 7. 不在本次范围

- 专家端接诊（接受转人工、回复消息）→ Spec 2
- 消息附件（图片/文件）→ Spec 2
- 消息已读回执 → Spec 2
- AI 流式输出（`consult.ai_typing`）→ Spec 2
- 历史会话列表页的完整 UI → 暂用接口，UI 留 Spec 2
