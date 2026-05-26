# 专家视角在线咨询队列对接设计

**日期：** 2026-05-26  
**模块：** ec-consult（后端）+ consultation/index.vue（前端）  
**需求来源：** Module 2「在线咨询」专家视角，待接诊/咨询中列表从硬编码改为真实后端数据，并支持专家发消息

---

## 1. 背景与目标

### 现状
- 前端专家视角队列（待接诊/咨询中）数据完全写死
- 后端 `GET /consult/sessions` 按用户 userId 查询，专家无法用此接口查自己的队列
- `POST /consult/sessions/{id}/messages` 校验 `userId == session.userId`，专家无法发消息

### 目标
- 专家可查看「待接诊」（`HUMAN_PENDING`，已转人工但专家未回复）和「咨询中」（`HUMAN_CHATTING`，专家已回复）两个队列
- 专家点击队列项可查看完整会话历史（含 AI 预问诊过程）
- 专家可发消息；首次发消息自动将会话从 `HUMAN_PENDING` → `HUMAN_CHATTING`
- AI 接待中（`AI_CHATTING`）的用户不出现在队列中

---

## 2. 接口设计（方案 B：专家独立前缀）

### 2.1 新增专家接口

| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/consult/expert/sessions` | 按 expertId 查队列 |
| `POST` | `/consult/expert/sessions/{id}/reply` | 专家发消息 |

#### `GET /consult/expert/sessions`

**请求参数：**
- `status`（必填）：`HUMAN_PENDING` 或 `HUMAN_CHATTING`
- `page`（默认 1），`pageSize`（默认 20）

**响应：** `List<ExpertQueueItemVO>`

```java
ExpertQueueItemVO {
    Long sessionId;
    String status;          // HUMAN_PENDING | HUMAN_CHATTING
    Long userId;
    String userNickname;    // 来自 UserInfoDTO.nickname，前端取首字作头像文字
    String lastMessage;
    LocalDateTime lastMessageAt;
    AiSummary aiSummary;    // 仅 HUMAN_PENDING 时有值
}
```

> **注：** `UserInfoDTO` 无 `avatar` 字段，不扩展它；前端沿用 `avatarText()` 取昵称首字渲染头像，与现有队列风格一致。

#### `POST /consult/expert/sessions/{id}/reply`

**请求体：** `{ "content": "..." }`

**逻辑：**
1. 校验会话 `expertId == 当前专家 id`
2. 会话状态为 `HUMAN_PENDING` → 变更为 `HUMAN_CHATTING`，推送 STOMP 帧 `consult.expert_joined`
3. 保存专家消息（senderType = `expert`，senderId = expertId）
4. 推送 STOMP 帧 `consult.expert_message` 至 `/topic/session.{id}`

### 2.2 修改现有接口

#### `GET /consult/sessions/{id}/messages`（双向鉴权）

原逻辑：仅校验 `session.userId == X-User-Id`

修改后：`session.userId == X-User-Id` **或** `session.expertId == 当前专家的 expertId` 均放行

---

## 3. 专家身份识别

网关透传 `X-User-Id`（专家账号的 userId）→ 调 `ExpertFeignClient.getExpertByUserId(userId)` 获取 expertId。  
若无专家记录则返回 `Result.failed(403, "非专家账号")`。

---

## 4. Feign 缺口（需新增）

| 服务 | 新增内部接口 | 新增 Feign 方法 |
|------|------------|----------------|
| `ec-expert` | `GET /internal/experts/by-user/{userId}` | `ExpertFeignClient.getExpertByUserId(Long userId)` |
| `ec-user` | `GET /internal/users/by-id/{userId}` | `UserFeignClient.getUserById(Long userId)` |

`getUserById` 用于组装 `ExpertQueueItemVO` 中的患者昵称/头像。

---

## 5. 状态流转

```
AI_CHATTING
     │ 用户点「转人工」
     ▼
HUMAN_PENDING   ← 专家「待接诊」列表
     │ 专家首次发消息（/expert/sessions/{id}/reply）
     ▼
HUMAN_CHATTING  ← 专家「咨询中」列表
     │ 任意一方关闭
     ▼
CLOSED
```

---

## 6. STOMP 事件扩展

| 事件名 | 触发时机 | 接收方 |
|--------|---------|--------|
| `consult.expert_joined` | 专家首次回复，状态变 HUMAN_CHATTING | 用户（已订阅 `/topic/session.{id}`） |
| `consult.expert_message` | 专家每次发消息 | 用户 |

专家端：点击队列项后订阅同一 `/topic/session.{id}`，接收用户新消息（若有）。

---

## 7. 前端改动

### network/consult.ts — 新增两个方法

```typescript
listExpertSessions: (status: 'HUMAN_PENDING' | 'HUMAN_CHATTING', page = 1, pageSize = 20)
expertReply: (sessionId: number, content: string)
```

### consultation/index.vue — 专家视角队列区

1. `onMounted` 或切换到 m2 Tab 时，并行请求两个列表
2. `queueTab` 切换时展示对应列表（`pendingList` / `activeList`）
3. 点击队列项：调 `GET /consult/sessions/{id}/messages` 加载历史，渲染聊天记录
4. 发消息：调 `expertReply`；返回后若状态变为 `HUMAN_CHATTING`，将该项从 `pendingList` 移入 `activeList`
5. 订阅 `/topic/session.{id}` 接收用户新消息（`consult.user_message` 帧）

---

## 8. 需要新增/修改的文件清单

### 后端

| # | 文件 | 操作 |
|---|------|------|
| 1 | `ec-user/UserController` | 新增 `GET /internal/users/by-id/{userId}` |
| 2 | `ec-api-user/UserFeignClient` | 新增 `getUserById` 方法 |
| 3 | `ec-expert/ExpertInternalController` | 新增 `GET /internal/experts/by-user/{userId}` |
| 4 | `ec-api-expert/ExpertFeignClient` | 新增 `getExpertByUserId` 方法 |
| 5 | `ec-consult/model/vo/ExpertQueueItemVO` | 新建 VO 类 |
| 6 | `ec-consult/controller/ExpertConsultController` | 新建 Controller |
| 7 | `ec-consult/service/ConsultSessionService` | 新增接口方法 |
| 8 | `ec-consult/service/impl/ConsultSessionServiceImpl` | 实现专家队列查询 + 发消息逻辑 |
| 9 | `ec-consult/controller/ConsultController` | 修改消息历史接口双向鉴权 |

### 前端

| # | 文件 | 操作 |
|---|------|------|
| 10 | `network/consult.ts` | 新增 `listExpertSessions`、`expertReply` |
| 11 | `pages/consultation/index.vue` | 专家队列区接入真实数据 |
