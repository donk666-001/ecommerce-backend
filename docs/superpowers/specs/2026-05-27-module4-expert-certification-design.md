# Module 4 专家认证 — 设计文档

**日期：** 2026-05-27  
**范围：** ec-expert 后端 + consultation/index.vue Module 4 + admin/index.vue 管理员审核面板

---

## 1. 背景与目标

当前 Module 4「专家认证」Tab 为静态 mock，目标是将其替换为真实的认证申请流程：

- 普通用户（role_id=1）填写信息 + 上传证件图片，提交认证申请
- 提交后展示当前申请状态（审核中 / 驳回原因 / 已通过）
- 管理员（role_id=3）在独立后台页面查看申请列表、查看图片、通过或驳回
- 审核通过后在 `expert` 表中创建专家记录，用户升为 role_id=2

---

## 2. 数据模型

### 2.1 BasicInfo（修改）

去掉原 `idNo` 字段，仅保留：

```java
private String realName;   // 真实姓名
private String bio;        // 个人简介
```

> 身份核验通过上传身份证图片（附件）由管理员人工核查，不做 OCR 或存储证件号。

### 2.2 Attachment（不变）

```java
private String docType;    // 见 §2.3
private String objectKey;  // MinIO objectKey
private String fileName;   // 原始文件名
private Long   size;       // 字节数
```

### 2.3 docType 枚举规范

| docType | 说明 | 角色 | 是否必填 |
|---|---|---|---|
| `id_card_front` | 身份证正面 | 全部 | 必填 |
| `id_card_back` | 身份证背面 | 全部 | 必填 |
| `medical_license` | 医师资格证 | DOCTOR | 必填 |
| `practice_cert` | 执业证 | DOCTOR | 必填 |
| `title_cert` | 职称证 | DOCTOR | 可选 |
| `nutrition_cert` | 营养师资质证 | NUTRITIONIST | 必填 |
| `rehab_cert` | 康复治疗师执业证 | REHAB | 必填 |
| `other_cert` | 其他资质证明 | GURU | 可选 |

### 2.4 ApplicationStatus 流转

```
无申请 / WITHDRAWN / REJECTED
       ↓ 用户提交
    SUBMITTED
       ↓ 管理员受理
    REVIEWING
       ↓ 管理员操作
  APPROVED / REJECTED
       ↓ 管理员签约（阶段二，暂不实现）
     SIGNED
       ↓ 管理员开通（阶段二，暂不实现）
    ACTIVATED
```

> SUBMITTED / REVIEWING 状态下用户可主动撤回（→ WITHDRAWN）  
> REJECTED 后用户可重新提交新申请

---

## 3. 后端 API（ec-expert，端口 8091）

### 3.1 用户端（需登录）

| 方法 | 路径 | 说明 |
|---|---|---|
| `POST` | `/experts/apply/attachment` | 上传单个附件（multipart/form-data），返回 `{objectKey, fileName, size}` |
| `POST` | `/experts/apply` | 提交认证申请，返回新申请 ID |
| `GET` | `/experts/apply/my` | 查询当前用户最新一条申请（不存在返回 null data） |
| `POST` | `/experts/apply/{id}/withdraw` | 撤回申请（仅 SUBMITTED/REVIEWING 可撤回） |

**SubmitApplicationRequest DTO：**
```json
{
  "roleType": "DOCTOR",
  "realName": "张三",
  "bio": "从事中医临床20年...",
  "attachments": [
    { "docType": "id_card_front", "objectKey": "expert-apply/1/uuid-身份证正面.jpg", "fileName": "身份证正面.jpg", "size": 204800 }
  ]
}
```

**校验规则：**
- `roleType` 非空
- `realName` 非空，长度 2-20
- `bio` 非空，长度 10-500
- `attachments` 非空，且包含该角色的所有必填 docType

**提交幂等性：** 用户已有 SUBMITTED/REVIEWING 状态的申请时，返回 400「申请已提交，请等待审核结果」。

### 3.2 管理员端（需 X-User-Privileges 含 "3"）

| 方法 | 路径 | 说明 |
|---|---|---|
| `GET` | `/experts/apply/admin/list` | 分页列表，支持 `status` 参数筛选，默认返回 SUBMITTED+REVIEWING |
| `GET` | `/experts/apply/admin/{id}` | 申请详情，含手机号（Feign 调 ec-user） |
| `POST` | `/experts/apply/admin/{id}/review` | 通过或驳回 |

**AdminReviewRequest DTO：**
```json
{ "action": "APPROVE" }
// 或
{ "action": "REJECT", "rejectReason": "证件不清晰", "rejectSuggestion": "请重新上传高清图片" }
```

**审核通过处理：**
1. `expert_application.status` → APPROVED，`reviewed_at` = now，`review_admin_id` = 当前管理员 userId
2. 在 `expert` 表 INSERT（若 userId 已存在则 UPDATE）：填充 `role_type`、`real_name`、`bio`、`status=APPROVED`、`approved_at`
3. 调用 `UserFeignClient` 更新用户 role_id 为 2（**注意：此步骤需 ec-user 提供内部接口，见 §5**）

**AdminApplicationVO 字段：**
```
id, status, roleType, userId,
realName (from basicInfo), bio (from basicInfo),
attachments (含 objectKey, fileName, docType),
phone (Feign 从 ec-user 取),
createdAt, reviewedAt,
rejectReason, rejectSuggestion
```

---

## 4. MinIO 集成（ec-expert）

- **依赖：** `io.minio:minio:8.5.17`（在 ec-expert pom.xml 新增）
- **配置（application.yaml）：**
  ```yaml
  minio:
    endpoint: http://localhost:9000
    access-key: minioadmin
    secret-key: minioadmin123
    bucket: mingyi-public
  ```
- **objectKey 格式：** `expert-apply/{userId}/{uuid}-{fileName}`  
  例：`expert-apply/42/550e8400-身份证正面.jpg`
- **图片 URL：** 公开桶，前端直接拼 `{minio.endpoint}/mingyi-public/{objectKey}`
- **MinioService 方法：**
  - `String upload(MultipartFile file, Long userId)` → 返回 objectKey

---

## 5. 依赖新接口（ec-user）

审核通过后需更新用户 role_id。新增内部接口（若尚未存在）：

```
POST /internal/users/{userId}/role
Body: { "roleId": 2 }
```

通过 `UserFeignClient` 调用（ec-api-user 新增 `updateUserRole` 方法）。

> 管理员手机号查询复用已有 `GET /internal/users/by-id/{userId}`。

---

## 6. 前端设计

### 6.1 consultation/index.vue — Module 4

**页面加载时：** 调用 `GET /experts/apply/my`，根据结果切换视图：

| 条件 | 视图 |
|---|---|
| 无申请 / REJECTED / WITHDRAWN | 表单视图 |
| SUBMITTED / REVIEWING | 状态视图（审核中）|
| APPROVED / SIGNED / ACTIVATED | 状态视图（审核通过）|

**表单视图包含：**
1. 角色选择（4 个 role card，点击高亮）
2. 基本信息：真实姓名（input）、个人简介（textarea）
3. 附件上传区：按选中角色动态渲染 upload slot
   - 点击 slot → `input[type=file]` → POST `/experts/apply/attachment` → 获得 objectKey
   - 上传成功：slot 显示 ✓ + 文件名
   - 上传中：显示 loading
4. 提交按钮：校验必填 slot 后 POST `/experts/apply`

**状态视图包含：**
- 进度条联动（SUBMITTED=步骤2，REVIEWING=步骤3，APPROVED=步骤4，SIGNED=步骤5，ACTIVATED=全完成）
- REJECTED：显示 `rejectReason` + `rejectSuggestion` + 「重新申请」按钮（清空表单回到表单视图）
- SUBMITTED/REVIEWING：显示「撤回申请」按钮

### 6.2 admin/index.vue（新建，路由 /admin）

**页面结构：**
1. 顶部：状态 Tab 筛选（全部 / 待审核 SUBMITTED / 审核中 REVIEWING / 已通过 / 已驳回）
2. 申请列表：表格行包含 姓名 / 用户ID / 手机号 / 角色 / bio（截断）/ 提交时间 / 操作
3. 点击一行展开详情抽屉（drawer）：
   - 展示所有附件图片（`<img>` 拼 MinIO URL）
   - bio 完整文字
   - 操作区：✅ 通过 / ❌ 驳回（驳回需填 rejectReason，可选填 rejectSuggestion）

**路由守卫：** 前端 `router.ts` 中检查 `role_id === 3`，非管理员重定向到首页。

### 6.3 src/network/expert.ts 新增方法

```typescript
uploadAttachment(file: File): Promise<{ objectKey, fileName, size }>
submitApplication(req: SubmitApplicationRequest): Promise<{ id }>
getMyApplication(): Promise<MyApplicationVO | null>
withdrawApplication(id: number): Promise<void>
adminListApplications(status?: string, page?, size?): Promise<PageResult<AdminApplicationVO>>
adminGetApplication(id: number): Promise<AdminApplicationVO>
adminReviewApplication(id: number, action: 'APPROVE'|'REJECT', reason?, suggestion?): Promise<void>
```

---

## 7. 安全规则

| 接口 | 网关 | 业务层 |
|---|---|---|
| `/experts/apply/**` | 已登录（anyExchange().authenticated()） | — |
| `/experts/apply/admin/**` | 已登录 | 读 X-User-Privileges，不含 "3" 返回 403 |
| `/admin`（前端路由） | — | router guard 检查 role_id === 3 |

---

## 8. 涉及文件清单

### 后端（ec-expert / ec-user / ec-api-user）

| # | 文件 | 操作 |
|---|---|---|
| 1 | `ec-services/ec-expert/pom.xml` | 新增 MinIO 依赖 |
| 2 | `ec-services/ec-expert/.../application.yaml` | 新增 minio 配置 |
| 3 | `ec-services/ec-expert/.../model/entity/vo/BasicInfo.java` | 删除 idNo 字段 |
| 4 | `ec-services/ec-expert/.../config/MinioConfig.java` | 新建：MinioClient Bean |
| 5 | `ec-services/ec-expert/.../service/MinioService.java` | 新建：upload 方法 |
| 6 | `ec-services/ec-expert/.../model/dto/SubmitApplicationRequest.java` | 新建 |
| 7 | `ec-services/ec-expert/.../model/dto/AdminReviewRequest.java` | 新建 |
| 8 | `ec-services/ec-expert/.../model/vo/MyApplicationVO.java` | 新建 |
| 9 | `ec-services/ec-expert/.../model/vo/AdminApplicationVO.java` | 新建 |
| 10 | `ec-services/ec-expert/.../service/ExpertApplicationService.java` | 新增方法签名 |
| 11 | `ec-services/ec-expert/.../service/impl/ExpertApplicationServiceImpl.java` | 实现全部方法 |
| 12 | `ec-services/ec-expert/.../controller/ExpertApplicationController.java` | 新建：用户端 + 管理员端接口 |
| 13 | `ec-services/ec-user/.../controller/UserInternalController.java` | 新增 POST /internal/users/{userId}/role |
| 14 | `ec-api/ec-api-user/.../UserFeignClient.java` | 新增 updateUserRole |

### 前端

| # | 文件 | 操作 |
|---|---|---|
| 15 | `src/network/expert.ts` | 新增 6 个 API 方法 |
| 16 | `src/pages/consultation/index.vue` | 替换 Module 4 静态 mock 为真实逻辑 |
| 17 | `src/pages/admin/index.vue` | 新建管理员审核页面 |
| 18 | `src/config/router.ts` | 新增 /admin 路由守卫 |

---

## 9. 不在本期范围

- 签约（SIGNED）和开通（ACTIVATED）步骤：由管理员线下完成，状态由后续独立功能驱动
- 证件加密存储（AES-256-GCM）：后续安全专项
- 认证撤销后 90 天物理删除附件：后续数据治理专项
- 管理员在后台发送审核通知消息：后续 ec-notification 集成
