# 在线咨询模块 UX 优化设计文档

**日期**：2026-05-27  
**范围**：ec-consult / ec-user / 前端 consultation 页 / 前端 login 页 / 前端 settings 页  
**状态**：待实现

---

## 背景

名医健康圈在线咨询模块存在三个体验与数据问题，需集中修复：

1. 专家在线状态不能实时刷新（用户必须手动刷新页面）
2. 转人工后状态提示文案顺序错误，且"医生已接入"提前出现
3. 专家视角下用户性别始终显示"未知"（根因：注册不收集性别 + 设置保存接口缺失 + 前端类型错误）

---

## Issue 1 · 专家在线状态实时刷新

### 根本原因

`consultation/index.vue` 的 `subscribeOnline` 回调：

```js
expertList.value[idx] = { ...expertList.value[idx], isOnline: online };
```

用 spread-replace 替换数组元素，创建了新对象。`selectedExpert.value` 仍持有旧对象引用，与 `expertList` 失联，导致聊天框头部在线标签不更新。

> STOMP 订阅（`useExpertOnlineSocket`）本身已正确建立，广播链路（`ExpertPresenceListener → /topic/expert.online.status`）也正常。

### 修复方案

改为直接属性赋值，保持对象引用一致：

```diff
- expertList.value[idx] = { ...expertList.value[idx], isOnline: online };
+ expertList.value[idx].isOnline = online;
```

**效果**：由于 `selectedExpert.value` 与 `expertList.value[idx]` 指向同一 Vue 响应式代理，属性变更会自动传播到：
- 专家卡片网格（`displayedExperts` computed）
- 专家全部弹窗（`filteredModalExperts` computed）
- 聊天框头部（`selectedExpert.isOnline`）

**改动范围**：`consultation/index.vue` 1 处

---

## Issue 2 · 转人工提示文案顺序

### 根本原因

`triggerHandoff()` 先从 HTTP 回调推送"⏳ 转人工请求已发送"，随后 STOMP 事件 `consult.transferred` 再推送"✓ AI 小结已生成"，导致顺序颠倒。

### 修复方案

**HTTP 回调**：只更新数据状态（`aiSummary`、`showAiSummary`），不推任何消息。

**STOMP `consult.transferred` 处理**：按正确顺序推三条消息：

```
1. ✓ AI 预问诊小结已生成，等待医生接入…   （success 绿色 sys 消息）
2. ⏳ 转人工请求已发送，等待医生接入…      （普通 sys 消息）
3. 📋 AI 预问诊小结（ai_summary 内联卡片）
```

**STOMP `consult.expert_joined` 处理**：保持不变，仅在专家真正回复后显示：

```
✓ 医生已接入，开始为您诊疗   （success 绿色）
```

**改动范围**：`consultation/index.vue` `triggerHandoff()` 和 `onStompMessage` 共 ~10 行

---

## Issue 3 · 用户性别显示

### 根本原因分析

| 层 | 问题 |
|---|---|
| 注册流程 | `UserRegisterDTO` 无 `gender` 字段，注册时无法填写，所有用户默认 `gender = 0`（未知） |
| 后端接口 | `PUT /users/profile` 接口不存在，设置页面保存静默失败 |
| 前端类型 | `IUserInfo.gender: string`，而后端返回 `Integer`（0/1/2），导致类型错误 |
| 表单初始化 | `info.gender \|\| "男"` 对整数 `0`（假值）错误地 fallback 到 `"男"` |
| Radio 值 | `el-radio value="男"/"女"`（字符串），而非整数 `1/2`，保存时传入类型错误的值 |

### 修复方案

#### 后端修改（`ec-services/ec-user`）

**1. `UserRegisterDTO` 新增 `gender` 字段**

```java
/** 性别：0-未知，1-男，2-女（可选，不传默认 0） */
@Schema(description = "性别：0-未知，1-男，2-女", example = "1")
private Integer gender;
```

**2. `UserServiceImpl.register()` 使用该字段**

```java
user.setGender(dto.getGender() != null ? dto.getGender() : 0);
```

**3. 新增 `UpdateProfileDTO`**

路径：`ec-services/ec-user/.../dto/UpdateProfileDTO.java`（service 层内部 DTO，不放 ec-api-user）

```java
@Data
public class UpdateProfileDTO {
    /** 昵称（可选，null 表示不更新） */
    private String nickname;
    /** 性别：0-未知，1-男，2-女（可选，null 表示不更新） */
    private Integer gender;
}
```

> `User` 实体目前不含 birthday / location / introduction，这些字段的前端表单项暂不对接后端，本次只实现 nickname + gender 更新。

**4. `UserController` 新增 `PUT /users/profile` 接口**

```java
@PutMapping("/users/profile")
@Operation(summary = "更新个人资料", description = "支持更新昵称和性别，null 字段不更新")
public Result<Void> updateProfile(@RequestBody UpdateProfileDTO dto) {
    // 从 SecurityContextHolder 取 userId（与 getUserInfo 逻辑相同）
    // 调用 userService.updateProfile(userId, dto)
}
```

**5. `UserServiceImpl.updateProfile()` 实现**

```java
// 使用 LambdaUpdateWrapper 仅更新非 null 字段，避免覆盖其他字段
// if (dto.getNickname() != null) wrapper.set(User::getNickname, dto.getNickname());
// if (dto.getGender()   != null) wrapper.set(User::getGender,   dto.getGender());
```

#### 前端修改

**`types/view/user.ts`**
```diff
- gender: string;
+ gender: number;   // 0=未知，1=男，2=女
```

**`store/user.ts` `emptyUserInfo()`**
```diff
- gender: "",
+ gender: 0,
```

**`login/index.vue` 注册表单**
- `registerForm` 新增 `gender: 0`
- 「确认密码」下方插入性别单选行（可选，默认不选=0）：
  ```
  ○ 男（1）   ○ 女（2）
  ```
- `submitRegister()` 提交时带上 `gender` 字段

**`network/user.ts` `register()`**
```diff
  static async register(data: {
      username: string;
      password: string;
      email: string;
+     gender?: number;
  })
```

**`settings/index.vue`**
```diff
- profileForm.gender = info.gender || "男";
+ profileForm.gender = info.gender ?? 0;

  // radio values（整数而非字符串）
- <el-radio value="男">男</el-radio>
- <el-radio value="女">女</el-radio>
+ <el-radio :value="1">男</el-radio>
+ <el-radio :value="2">女</el-radio>
```

- `profileForm.gender` 类型从 `string` 改为 `number`，初始值改为 `0`
- `saveProfile()` 中只发送 `nickname` 和 `gender`（去掉后端不支持的 birthday / location / introduction），其余表单字段留作展示但暂不提交：

```diff
  const result = await ApiUser.updateProfile({
+     nickname: profileForm.nickName,
      gender: profileForm.gender,
-     birthday: profileForm.birthday ? new Date(profileForm.birthday) : undefined,
-     location: profileForm.location,
-     introduction: profileForm.introduction,
  });
```

---

## 数据流验证（修复后）

```
用户注册（gender=1）
  → UserRegisterDTO.gender = 1
  → User.gender = 1（DB）
  → getUserById() → UserInfoDTO.gender = 1
  → listExpertQueue() → ExpertQueueItemVO.userGender = 1
  → genderLabel(1) = "男" ✓
```

```
用户在设置页更新性别（选"女"=2，点保存）
  → PUT /users/profile { gender: 2 }
  → UserServiceImpl.updateProfile() → UPDATE user SET gender=2
  → 下次专家视图拉队列 → genderLabel(2) = "女" ✓
```

---

## 改动文件清单

| 文件 | 类型 | 改动描述 |
|------|------|----------|
| `ec-services/ec-user/.../UserRegisterDTO.java` | 后端 | 新增 `gender` 字段 |
| `ec-services/ec-user/.../UpdateProfileDTO.java` | 后端（新建） | 昵称 + 性别更新 DTO |
| `ec-services/ec-user/.../UserController.java` | 后端 | 新增 `PUT /users/profile` |
| `ec-services/ec-user/.../UserService.java` | 后端 | 新增 `updateProfile` 方法签名 |
| `ec-services/ec-user/.../UserServiceImpl.java` | 后端 | 实现 `register()` 加 gender + `updateProfile()` |
| `ec-gateway/.../SecurityConfig.java` | 后端 | 确认 `PUT /users/profile` 在认证路由下（无需改） |
| `src/types/view/user.ts` | 前端 | `gender: string → number` |
| `src/store/user.ts` | 前端 | `emptyUserInfo()` gender 初始值 `"" → 0` |
| `src/pages/login/index.vue` | 前端 | 注册表单加性别选项 |
| `src/network/user.ts` | 前端 | `register()` 加 `gender?` 参数 |
| `src/pages/settings/index.vue` | 前端 | 修复 radio 值类型 + 初始化 fallback |
| `src/pages/consultation/index.vue` | 前端 | Issue 1（直接赋值）+ Issue 2（STOMP 消息顺序） |

共 **12 个文件**，其中新建 1 个（`UpdateProfileDTO.java`）。
