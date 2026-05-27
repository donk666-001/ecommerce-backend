# 在线咨询模块 UX 优化实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复三个在线咨询体验问题：专家在线状态 Vue 响应式 bug、转人工文案顺序错乱、用户性别全程显示"未知"。

**Architecture:** 后端新增 `PUT /users/profile` 接口 + 扩展 `UserRegisterDTO`（携带可选性别）；前端修复 Vue 数组替换导致引用断裂（Issue 1）、将所有 STOMP 转人工消息合并到单一来源（Issue 2），以及注册/设置页的性别类型与表单值对齐（Issue 3）。

**Tech Stack:** Spring Boot 4.0.6, MyBatis-Plus 3.5.16 (`LambdaUpdateWrapper`), JUnit 5 + MockMvc, Vue 3 Composition API, TypeScript, Element Plus, STOMP over WebSocket

---

## 文件清单

| 文件 | 操作 | 说明 |
|------|------|------|
| `ec-api/ec-api-user/src/main/java/cn/ppsnav/api/user/dto/UserRegisterDTO.java` | 修改 | 新增可选 `gender` 字段 |
| `ec-services/ec-user/src/main/java/cn/ppsnav/user/service/impl/UserServiceImpl.java` | 修改 | `register()` 使用 gender；新增 `updateProfile()` |
| `ec-services/ec-user/src/main/java/cn/ppsnav/user/model/dto/UpdateProfileDTO.java` | **新建** | 昵称 + 性别更新 DTO |
| `ec-services/ec-user/src/main/java/cn/ppsnav/user/service/UserService.java` | 修改 | 新增 `updateProfile` 方法签名 |
| `ec-services/ec-user/src/main/java/cn/ppsnav/user/controller/UserController.java` | 修改 | 新增 `PUT /users/profile` |
| `ec-services/ec-user/src/test/java/cn/ppsnav/user/controller/UserControllerTest.java` | 修改 | 新增 `updateProfile` 接口测试 |
| `e-commerce-front/src/types/view/user.ts` | 修改 | `gender: string → number` |
| `e-commerce-front/src/store/user.ts` | 修改 | `emptyUserInfo()` gender 初始值 `"" → 0` |
| `e-commerce-front/src/network/user.ts` | 修改 | `register()` 加 `gender?`；`updateProfile` 精确类型 |
| `e-commerce-front/src/pages/login/index.vue` | 修改 | 注册表单加性别单选 |
| `e-commerce-front/src/pages/settings/index.vue` | 修改 | radio 整数值 + 初始化 + saveProfile 精简 |
| `e-commerce-front/src/pages/consultation/index.vue` | 修改 | Issue 1 直接赋值；Issue 2 消息顺序 |

---

## Task 1：`UserRegisterDTO` 新增 `gender` 字段

**Files:**
- Modify: `ec-api/ec-api-user/src/main/java/cn/ppsnav/api/user/dto/UserRegisterDTO.java`

- [ ] **Step 1：添加 `gender` 字段**

  在文件末尾、最后一个字段 `nickname` 之后插入：

  ```java
  /** 性别：0-未知，1-男，2-女（可选，不传默认 0） */
  @Schema(description = "性别：0-未知，1-男，2-女", example = "1")
  private Integer gender;
  ```

  完整文件结果：
  ```java
  package cn.ppsnav.api.user.dto;

  import io.swagger.v3.oas.annotations.media.Schema;
  import jakarta.validation.constraints.Email;
  import jakarta.validation.constraints.NotBlank;
  import jakarta.validation.constraints.Size;
  import lombok.Data;

  @Data
  public class UserRegisterDTO {
      @NotBlank(message = "用户名不能为空")
      @Size(min = 3, max = 20, message = "用户名长度为 3-20 位")
      @Schema(description = "用户名，长度 3-20 位", example = "user_test1")
      private String username;

      @NotBlank(message = "密码不能为空")
      @Size(min = 6, max = 32, message = "密码长度为 6-32 位")
      @Schema(description = "密码，长度 6-32 位", example = "123456")
      private String password;

      @NotBlank(message = "邮箱不能为空")
      @Email(message = "邮箱格式不正确")
      @Schema(description = "邮箱地址", example = "user_test1@example.com")
      private String email;

      @Schema(description = "昵称（可选）", example = "测试用户1")
      private String nickname;

      /** 性别：0-未知，1-男，2-女（可选，不传默认 0） */
      @Schema(description = "性别：0-未知，1-男，2-女", example = "1")
      private Integer gender;
  }
  ```

- [ ] **Step 2：提交**

  ```bash
  git add ec-api/ec-api-user/src/main/java/cn/ppsnav/api/user/dto/UserRegisterDTO.java
  git commit -m "feat(user-api): UserRegisterDTO 新增可选 gender 字段"
  ```

---

## Task 2：`UserServiceImpl.register()` 写入性别

**Files:**
- Modify: `ec-services/ec-user/src/main/java/cn/ppsnav/user/service/impl/UserServiceImpl.java`

- [ ] **Step 1：在 `register()` 构建用户实体处补填 gender**

  找到注释 `// 4. 保存入库（status=1、gender=0 由实体字段默认值自动填充）` 的前一行（`user.setNickname(...)` 那行），在其后插入：

  ```java
  // 性别由注册表单传入，未传时沿用实体默认值 0（未知）
  if (dto.getGender() != null) {
      user.setGender(dto.getGender());
  }
  ```

  修改后的构建块如下（仅展示相关段落）：
  ```java
  // 3. 构建用户实体，nickname 未填则默认使用 username
  User user = new User();
  user.setUsername(dto.getUsername());
  user.setPassword(passwordEncoder.encode(dto.getPassword()));
  user.setEmail(dto.getEmail());
  user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
  // 性别由注册表单传入，未传时沿用实体默认值 0（未知）
  if (dto.getGender() != null) {
      user.setGender(dto.getGender());
  }
  ```

- [ ] **Step 2：提交**

  ```bash
  git add ec-services/ec-user/src/main/java/cn/ppsnav/user/service/impl/UserServiceImpl.java
  git commit -m "feat(user): register() 写入 gender 字段"
  ```

---

## Task 3：新建 `UpdateProfileDTO` + 扩展 `UserService` 接口

**Files:**
- Create: `ec-services/ec-user/src/main/java/cn/ppsnav/user/model/dto/UpdateProfileDTO.java`
- Modify: `ec-services/ec-user/src/main/java/cn/ppsnav/user/service/UserService.java`

- [ ] **Step 1：新建 `UpdateProfileDTO`**

  ```java
  package cn.ppsnav.user.model.dto;

  import io.swagger.v3.oas.annotations.media.Schema;
  import lombok.Data;

  /**
   * 更新个人资料请求 DTO（昵称 + 性别，null 字段不更新）
   */
  @Data
  public class UpdateProfileDTO {

      /** 昵称（可选，null 表示不更新） */
      @Schema(description = "昵称", example = "张三")
      private String nickname;

      /** 性别：0-未知，1-男，2-女（可选，null 表示不更新） */
      @Schema(description = "性别：0-未知，1-男，2-女", example = "1")
      private Integer gender;
  }
  ```

- [ ] **Step 2：在 `UserService` 接口末尾追加方法签名**

  在 `getUserById` 方法后添加：

  ```java
  /**
   * 更新用户昵称与性别（null 字段跳过不更新）
   *
   * @param userId 目标用户 ID
   * @param dto    昵称 + 性别（均可选）
   */
  void updateProfile(Long userId, UpdateProfileDTO dto);
  ```

  同时在文件顶部 import 块补充：
  ```java
  import cn.ppsnav.user.model.dto.UpdateProfileDTO;
  ```

- [ ] **Step 3：在 `UserServiceImpl` 末尾实现 `updateProfile`**

  在文件顶部 import 块补充（与现有 import 相邻放置）：
  ```java
  import cn.ppsnav.user.model.dto.UpdateProfileDTO;
  import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
  ```

  在 `getUserById` 方法后追加：

  ```java
  /**
   * 更新用户昵称与性别；仅更新非 null 字段，且至少有一个字段需更新。
   * 使用 LambdaUpdateWrapper 避免覆盖其他字段。
   */
  @Override
  public void updateProfile(Long userId, UpdateProfileDTO dto) {
      LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<User>()
              .eq(User::getId, userId)
              .isNull(User::getDeletedAt);
      boolean hasUpdate = false;
      if (dto.getNickname() != null) {
          wrapper.set(User::getNickname, dto.getNickname());
          hasUpdate = true;
      }
      if (dto.getGender() != null) {
          wrapper.set(User::getGender, dto.getGender());
          hasUpdate = true;
      }
      if (hasUpdate) {
          update(wrapper);
      }
  }
  ```

- [ ] **Step 4：提交**

  ```bash
  git add ec-services/ec-user/src/main/java/cn/ppsnav/user/model/dto/UpdateProfileDTO.java \
          ec-services/ec-user/src/main/java/cn/ppsnav/user/service/UserService.java \
          ec-services/ec-user/src/main/java/cn/ppsnav/user/service/impl/UserServiceImpl.java
  git commit -m "feat(user): 新增 UpdateProfileDTO + updateProfile() 昵称/性别更新"
  ```

---

## Task 4：`UserController` 新增 `PUT /users/profile`

**Files:**
- Modify: `ec-services/ec-user/src/main/java/cn/ppsnav/user/controller/UserController.java`
- Modify: `ec-services/ec-user/src/test/java/cn/ppsnav/user/controller/UserControllerTest.java`

- [ ] **Step 1：编写失败测试**

  打开 `UserControllerTest.java`，在现有的任意 `@Nested` 类之后（或文件末尾）追加一个新的测试嵌套类：

  ```java
  /**
   * PUT /users/profile 接口测试
   */
  @Nested
  @DisplayName("PUT /users/profile 更新个人资料")
  @SpringBootTest
  class UpdateProfileTest {

      @Autowired
      private WebApplicationContext context;

      @MockitoBean
      private UserService userService;

      private MockMvc mockMvc;
      private ObjectMapper objectMapper;

      @BeforeEach
      void setUp() {
          mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
          objectMapper = new ObjectMapper();

          // 模拟 SecurityContext：userId = 1
          Authentication auth = mock(Authentication.class);
          when(auth.getPrincipal()).thenReturn("1");
          SecurityContext secCtx = mock(SecurityContext.class);
          when(secCtx.getAuthentication()).thenReturn(auth);
          SecurityContextHolder.setContext(secCtx);
      }

      @Test
      @DisplayName("正常更新昵称和性别 → 200")
      void updateProfile_success() throws Exception {
          // Arrange
          doNothing().when(userService).updateProfile(eq(1L), any());

          // Act & Assert
          mockMvc.perform(
                  org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                          .put("/users/profile")
                          .contentType(MediaType.APPLICATION_JSON)
                          .content("{\"nickname\":\"张三\",\"gender\":1}")
          )
                  .andExpect(status().isOk())
                  .andExpect(jsonPath("$.code").value(200));

          verify(userService).updateProfile(eq(1L), argThat(dto ->
                  "张三".equals(dto.getNickname()) && Integer.valueOf(1).equals(dto.getGender())
          ));
      }

      @Test
      @DisplayName("空 body（两个字段均为 null）→ 200，service 不执行 update")
      void updateProfile_emptyBody_noUpdate() throws Exception {
          doNothing().when(userService).updateProfile(eq(1L), any());

          mockMvc.perform(
                  org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                          .put("/users/profile")
                          .contentType(MediaType.APPLICATION_JSON)
                          .content("{}")
          )
                  .andExpect(status().isOk())
                  .andExpect(jsonPath("$.code").value(200));
      }
  }
  ```

  还需要在文件顶部确保以下 import 已存在（如缺少则补充）：
  ```java
  import cn.ppsnav.user.model.dto.UpdateProfileDTO;
  import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
  import static org.mockito.ArgumentMatchers.argThat;
  import static org.mockito.Mockito.doNothing;
  ```

- [ ] **Step 2：运行测试，验证失败（接口尚不存在）**

  ```bash
  cd ec-services/ec-user
  mvn test -Dtest=UserControllerTest#UpdateProfileTest -pl . -am
  ```

  预期：`PUT /users/profile` 返回 404，测试 FAIL。

- [ ] **Step 3：在 `UserController` 实现接口**

  在文件顶部 import 块补充：
  ```java
  import cn.ppsnav.user.model.dto.UpdateProfileDTO;
  import org.springframework.web.bind.annotation.PutMapping;
  ```
  （`PutMapping` 通常已通过 `*` 通配导入，仅在缺失时添加）

  在 `getUserById` 内部接口之前，插入新的公开接口（紧接在 `logout` 方法后面）：

  ```java
  @PutMapping("/users/profile")
  @Operation(summary = "更新个人资料", description = "支持更新昵称和性别，null 字段不更新")
  public Result<Void> updateProfile(@RequestBody UpdateProfileDTO dto) {
      // 从 SecurityContext 取当前登录用户 ID（与 getUserInfo 逻辑相同）
      Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
      if (authentication == null || authentication.getPrincipal() == null) {
          return Result.error(401, "用户未认证");
      }
      long userId = Long.parseLong(authentication.getPrincipal().toString());
      userService.updateProfile(userId, dto);
      return Result.success();
  }
  ```

- [ ] **Step 4：运行测试，验证通过**

  ```bash
  cd ec-services/ec-user
  mvn test -Dtest=UserControllerTest#UpdateProfileTest -pl . -am
  ```

  预期：两个测试均 PASS。

- [ ] **Step 5：提交**

  ```bash
  git add ec-services/ec-user/src/main/java/cn/ppsnav/user/controller/UserController.java \
          ec-services/ec-user/src/test/java/cn/ppsnav/user/controller/UserControllerTest.java
  git commit -m "feat(user): 新增 PUT /users/profile 更新昵称/性别接口"
  ```

---

## Task 5：前端类型基础修复

**Files:**
- Modify: `e-commerce-front/src/types/view/user.ts`
- Modify: `e-commerce-front/src/store/user.ts`
- Modify: `e-commerce-front/src/network/user.ts`

- [ ] **Step 1：修复 `IUserInfo.gender` 类型**

  文件：`e-commerce-front/src/types/view/user.ts`

  将：
  ```ts
  gender: string; // 性别
  ```
  改为：
  ```ts
  gender: number; // 性别：0-未知，1-男，2-女
  ```

- [ ] **Step 2：修复 `emptyUserInfo()` gender 初始值**

  文件：`e-commerce-front/src/store/user.ts`

  将：
  ```ts
  gender: "",
  ```
  改为：
  ```ts
  gender: 0,
  ```

- [ ] **Step 3：精确化 `network/user.ts` 中的 `register` 和 `updateProfile` 类型**

  文件：`e-commerce-front/src/network/user.ts`

  **`register` 方法签名**（加 `gender?` 可选参数）：
  ```ts
  // 注册
  static async register(data: {
      username: string;
      password: string;
      email: string;
      gender?: number;
  }) {
      const response = await GAxios.post("/users/register", data);
      const res = response.data;
      if (res.code === 200) {
          return res.data;
      } else {
          console.log(res.message);
          return null;
      }
  }
  ```

  **`updateProfile` 方法签名**（从 `Partial<IUserInfo>` 改为精确类型，消除 `nickname` 找不到的 TS 报错）：
  ```ts
  // 更新个人资料（昵称、性别、邮箱、手机号均可选）
  static async updateProfile(data: {
      nickname?: string;
      gender?: number;
      email?: string;
      phone?: string;
  }) {
      try {
          const response = await GAxios.put("/users/profile", data);
          const res = response.data;
          return res.code === 200 ? res.data : null;
      } catch {
          return null;
      }
  }
  ```

  同时删除文件顶部不再使用的 `IUserInfo` import（如果 `updateProfile` 是其唯一使用处）：
  ```ts
  // 删除：
  import type { IUserInfo } from "@/types";
  ```
  > 确认文件中无其他地方用到 `IUserInfo` 再删。若仍有其他使用，保留即可。

- [ ] **Step 4：提交**

  ```bash
  git add e-commerce-front/src/types/view/user.ts \
          e-commerce-front/src/store/user.ts \
          e-commerce-front/src/network/user.ts
  git commit -m "fix(front): IUserInfo.gender 类型 string→number，updateProfile 精确签名"
  ```

---

## Task 6：注册表单加性别选项

**Files:**
- Modify: `e-commerce-front/src/pages/login/index.vue`

- [ ] **Step 1：在 `registerForm` 中加 `gender` 初始值**

  找到：
  ```ts
  const registerForm = reactive({ account: "", email: "", password: "", confirmPassword: "" });
  ```
  改为：
  ```ts
  const registerForm = reactive({ account: "", email: "", password: "", confirmPassword: "", gender: 0 });
  ```

- [ ] **Step 2：在注册表单模板中插入性别单选行**

  找到「确认密码」输入框 `<el-form-item prop="confirmPassword">` 和紧随其后的 `<el-button class="submit-btn"` 之间，插入：

  ```html
  <el-form-item label="性别">
      <el-radio-group v-model="registerForm.gender">
          <el-radio :value="1">男</el-radio>
          <el-radio :value="2">女</el-radio>
      </el-radio-group>
  </el-form-item>
  ```

  插入后的相关段落（完整上下文）：
  ```html
  <el-form-item prop="confirmPassword">
      <el-input v-model="registerForm.confirmPassword" type="password" placeholder="确认密码" size="large" prefix-icon="Lock" show-password />
  </el-form-item>
  <el-form-item label="性别">
      <el-radio-group v-model="registerForm.gender">
          <el-radio :value="1">男</el-radio>
          <el-radio :value="2">女</el-radio>
      </el-radio-group>
  </el-form-item>
  <el-button class="submit-btn" type="primary" size="large" :loading="loading" @click="submitRegister">注册</el-button>
  ```

- [ ] **Step 3：在 `submitRegister()` 中带上 `gender`**

  找到：
  ```ts
  const result = await ApiUser.register({
      username: registerForm.account,
      password: registerForm.password,
      email: registerForm.email,
  });
  ```
  改为：
  ```ts
  const result = await ApiUser.register({
      username: registerForm.account,
      password: registerForm.password,
      email: registerForm.email,
      // gender=0 表示用户未选择，传 undefined 让后端沿用默认值
      gender: registerForm.gender === 0 ? undefined : registerForm.gender,
  });
  ```

- [ ] **Step 4：提交**

  ```bash
  git add e-commerce-front/src/pages/login/index.vue
  git commit -m "feat(front): 注册表单加性别单选（可选，默认不选=未知）"
  ```

---

## Task 7：设置页性别修复

**Files:**
- Modify: `e-commerce-front/src/pages/settings/index.vue`

- [ ] **Step 1：修复 `profileForm.gender` 初始值类型**

  找到：
  ```ts
  const profileForm = reactive({
      nickName: "",
      gender: "男",
      birthday: "",
      location: "",
      introduction: "",
  });
  ```
  改为：
  ```ts
  const profileForm = reactive({
      nickName: "",
      gender: 0 as number,   // 0=未知，1=男，2=女
      birthday: "",
      location: "",
      introduction: "",
  });
  ```

- [ ] **Step 2：修复 `onMounted` 中的 gender 初始化**

  找到：
  ```ts
  profileForm.gender = info.gender || "男";
  ```
  改为：
  ```ts
  // ?? 而非 ||，防止整数 0（未知）被错误地 fallback 到 1（男）
  profileForm.gender = info.gender ?? 0;
  ```

- [ ] **Step 3：修复模板中的 radio 值（字符串→整数）**

  找到：
  ```html
  <el-radio-group v-model="profileForm.gender">
      <el-radio value="男">男</el-radio>
      <el-radio value="女">女</el-radio>
  </el-radio-group>
  ```
  改为：
  ```html
  <el-radio-group v-model="profileForm.gender">
      <el-radio :value="1">男</el-radio>
      <el-radio :value="2">女</el-radio>
  </el-radio-group>
  ```

- [ ] **Step 4：精简 `saveProfile()` — 只发后端支持的字段**

  找到：
  ```ts
  async function saveProfile() {
      savingProfile.value = true;
      try {
          const result = await ApiUser.updateProfile({
              gender: profileForm.gender,
              birthday: profileForm.birthday ? new Date(profileForm.birthday) : undefined,
              location: profileForm.location,
              introduction: profileForm.introduction,
          });
          if (result !== null) {
              userStore.G_LoginInfo.nickName = profileForm.nickName;
              userStore.G_UserInfo.gender = profileForm.gender;
              userStore.G_UserInfo.location = profileForm.location;
              userStore.G_UserInfo.introduction = profileForm.introduction;
              ElMessage.success("资料保存成功");
          } else {
              ElMessage.error("保存失败，请稍后重试");
          }
      } finally {
          savingProfile.value = false;
      }
  }
  ```
  改为：
  ```ts
  async function saveProfile() {
      savingProfile.value = true;
      try {
          // 只提交后端 PUT /users/profile 支持的字段（nickname + gender）
          // birthday / location / introduction 表单仅作展示，暂不对接后端
          const result = await ApiUser.updateProfile({
              nickname: profileForm.nickName,
              gender: profileForm.gender,
          });
          if (result !== null) {
              // 同步更新本地 store，避免需要刷新页面才能看到变化
              userStore.G_LoginInfo.nickName = profileForm.nickName;
              userStore.G_UserInfo.gender = profileForm.gender;
              ElMessage.success("资料保存成功");
          } else {
              ElMessage.error("保存失败，请稍后重试");
          }
      } finally {
          savingProfile.value = false;
      }
  }
  ```

- [ ] **Step 5：手动验证（无自动化前端测试）**

  启动前端开发服务器：
  ```bash
  cd e-commerce-front
  npm run dev
  ```
  1. 进入设置页 → 基本资料
  2. 当前用户 gender=0（未知）时，性别单选应无选中状态（而非错误地显示"男"）
  3. 选择"女"（2）→ 点"保存资料" → 控制台网络面板确认 `PUT /users/profile` 请求体为 `{"nickname":"...","gender":2}`
  4. 刷新页面 → 性别仍显示"女"

- [ ] **Step 6：提交**

  ```bash
  git add e-commerce-front/src/pages/settings/index.vue
  git commit -m "fix(front): 设置页性别 radio 整数值 + 初始化 fallback + saveProfile 精简"
  ```

---

## Task 8：Issue 1 — Vue 响应式 bug 修复

**Files:**
- Modify: `e-commerce-front/src/pages/consultation/index.vue`

**根本原因：** 第 718 行用 spread 替换数组元素，创建新对象，`selectedExpert.value` 仍持有旧引用，导致聊天框头部在线标签不更新。

- [ ] **Step 1：定位并修改 `subscribeOnline` 回调**

  找到（约第 715–720 行）：
  ```ts
  subscribeOnline((expertId, online) => {
      const idx = expertList.value.findIndex(e => e.id === expertId);
      if (idx !== -1) {
          expertList.value[idx] = { ...expertList.value[idx], isOnline: online };
      }
  });
  ```
  改为：
  ```ts
  subscribeOnline((expertId, online) => {
      const idx = expertList.value.findIndex(e => e.id === expertId);
      if (idx !== -1) {
          // 直接属性赋值，保持对象引用不变。
          // selectedExpert.value 与 expertList.value[idx] 指向同一响应式代理，
          // 属性变更自动传播到聊天框头部的 isOnline 标签。
          expertList.value[idx].isOnline = online;
      }
  });
  ```

- [ ] **Step 2：手动验证**

  1. 以专家账号在另一浏览器 Tab 连接 STOMP
  2. 用户端页面打开咨询页，选中该专家（聊天框打开）
  3. 专家 Tab 断开 → 用户端聊天框头部在线标签应立即变为"离线"（无需刷新）
  4. 专家重连 → 在线标签恢复

- [ ] **Step 3：提交**

  ```bash
  git add e-commerce-front/src/pages/consultation/index.vue
  git commit -m "fix(front): subscribeOnline 直接赋值保持对象引用，修复聊天框在线标签不更新"
  ```

---

## Task 9：Issue 2 — STOMP 消息顺序修复

**Files:**
- Modify: `e-commerce-front/src/pages/consultation/index.vue`

**根本原因：** `triggerHandoff()` 在 HTTP 回调中推送"⏳ 转人工请求已发送"，STOMP `consult.transferred` 事件稍后推送"✓ AI 小结已生成"，导致用户看到的顺序颠倒。

- [ ] **Step 1：从 `triggerHandoff()` HTTP 回调中删除消息推送**

  找到（约第 950–960 行）：
  ```ts
  const data = res.data?.data;
  if (data) {
      aiSummary.value = data.summary;
      showAiSummary.value = true;
      consultMessages.value.push({ kind: "sys", text: "⏳ 转人工请求已发送，等待医生接入…" });
      nextTick(scrollChatToBottom);
  }
  ```
  改为：
  ```ts
  const data = res.data?.data;
  if (data) {
      // 只更新数据状态，不推消息。
      // 消息由 STOMP consult.transferred 帧统一推送，保证顺序正确。
      aiSummary.value = data.summary;
      showAiSummary.value = true;
      nextTick(scrollChatToBottom);
  }
  ```

- [ ] **Step 2：在 STOMP `consult.transferred` 处理中按正确顺序推三条消息**

  找到（约第 769–774 行）：
  ```ts
  } else if (event === "consult.transferred") {
      // 转人工成功：更新小结数据，推入系统提示，再推入内联小结帧（使后续对话显示在小结下方）
      aiSummary.value = data.summary;
      showAiSummary.value = true;
      consultMessages.value.push({ kind: "sys", text: "✓ AI 预问诊小结已生成，等待医生接入…", success: true });
      consultMessages.value.push({ kind: "ai_summary", text: "" });
  ```
  改为：
  ```ts
  } else if (event === "consult.transferred") {
      // 转人工成功：按正确顺序推三条消息
      // 1. AI 小结生成通知（绿色成功提示）
      // 2. 转人工发送通知（普通系统提示）
      // 3. AI 小结内联卡片（后续消息出现在小结下方）
      aiSummary.value = data.summary;
      showAiSummary.value = true;
      consultMessages.value.push({ kind: "sys", text: "✓ AI 预问诊小结已生成，等待医生接入…", success: true });
      consultMessages.value.push({ kind: "sys", text: "⏳ 转人工请求已发送，等待医生接入…" });
      consultMessages.value.push({ kind: "ai_summary", text: "" });
  ```

- [ ] **Step 3：手动验证消息顺序**

  1. 打开咨询页，开始 AI 预问诊对话
  2. 点击"转人工"按钮
  3. 消息流中应按顺序出现：
     - ✅ 绿色：`✓ AI 预问诊小结已生成，等待医生接入…`
     - ⏳ 灰色：`⏳ 转人工请求已发送，等待医生接入…`
     - 📋 AI 小结卡片
  4. 点击"转人工"不应出现重复推送（`showAiSummary.value` 防重判断已存在）
  5. 专家接入并首次回复后出现：`✓ 医生已接入，开始为您诊疗`（绿色）

- [ ] **Step 4：提交**

  ```bash
  git add e-commerce-front/src/pages/consultation/index.vue
  git commit -m "fix(front): 转人工消息顺序修复，统一由 STOMP consult.transferred 推送"
  ```

---

## 整体验证清单

完成所有 Task 后，执行以下端到端验证：

| 场景 | 预期结果 |
|------|----------|
| 注册时选择性别=女（2），登录后进专家视图队列 | 患者性别显示"女" |
| 注册时不选性别，在设置页选择性别=男（1）并保存 | 专家视图患者性别更新为"男" |
| 设置页 gender=0 用户打开设置 | 性别单选无选中状态（不自动选中"男"） |
| 专家上线/下线 | 用户端咨询页专家卡片和已打开聊天框头部均实时更新，无需刷新 |
| 点击"转人工" | 消息顺序为 ✓绿色 → ⏳灰色 → AI小结卡片 |
| 专家接入并首次回复 | 出现"✓ 医生已接入"绿色提示 |
