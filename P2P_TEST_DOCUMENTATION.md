# P2P Service 测试文档

## 测试概述

本项目为 P2PService 提供了完整的测试套件，包括集成测试和单元测试。

## 测试文件说明

### 1. P2PServiceTest.java - 集成测试
**位置**: `src/test/java/cn/ppsnav/ECommerce/service/P2PServiceTest.java`

**用途**: 测试 P2P 服务在 Spring Boot 容器中的完整功能

**测试内容**:
- ✅ P2P 服务初始化
- ✅ 节点 ID 生成和获取
- ✅ 监听地址配置
- ✅ 完整连接信息
- ✅ 已连接节点列表管理
- ✅ 节点连接功能（有效和无效地址）
- ✅ NodeInfo 数据结构
- ✅ 服务关闭

**运行方式**:
```bash
mvn test -Dtest=P2PServiceTest
```

### 2. P2PServiceNodeInfoTest.java - 单元测试
**位置**: `src/test/java/cn/ppsnav/ECommerce/service/P2PServiceNodeInfoTest.java`

**用途**: 独立测试 NodeInfo 数据结构，不依赖 Spring 容器

**测试内容**:
- ✅ 构造函数
- ✅ Getter/Setter 方法
- ✅ 时间戳验证
- ✅ 状态转换
- ✅ 不同参数创建
- ✅ 端口范围
- ✅ 空值处理
- ✅ 多次修改

**运行方式**:
```bash
mvn test -Dtest=P2PServiceNodeInfoTest
```

### 3. P2PServicePrivateMethodTest.java - 私有方法测试
**位置**: `src/test/java/cn/ppsnav/ECommerce/service/P2PServicePrivateMethodTest.java`

**用途**: 通过反射测试私有方法 bytesToHex

**测试内容**:
- ✅ 空数组转换
- ✅ 单字节转换
- ✅ 多字节转换
- ✅ 全零/全FF字节
- ✅ 负数字节处理
- ✅ 32字节节点ID转换
- ✅ 大小写一致性
- ✅ 边界值测试
- ✅ 可预测数据
- ✅ 大数组性能
- ✅ null 输入处理
- ✅ 重复调用一致性

**运行方式**:
```bash
mvn test -Dtest=P2PServicePrivateMethodTest
```

### 4. P2pConfigTest.java - 配置测试
**位置**: `src/test/java/cn/ppsnav/ECommerce/service/P2pConfigTest.java`

**用途**: 测试 P2pConfig 配置类的正确性

**测试内容**:
- ✅ 默认值验证
- ✅ IP 地址设置
- ✅ 端口设置
- ✅ NetworkId 设置
- ✅ NodeID 设置
- ✅ 连接数配置
- ✅ 功能开关
- ✅ 完整配置
- ✅ 多次修改
- ✅ IPv6 地址
- ✅ LAN IP 地址
- ✅ toString 方法

**运行方式**:
```bash
mvn test -Dtest=P2pConfigTest
```

## 运行所有测试

### 运行全部测试
```bash
mvn test
```

### 运行特定包的测试
```bash
mvn test -Dtest="cn.ppsnav.ECommerce.service.*"
```

### 生成测试报告
```bash
mvn test surefire-report:report
```

测试报告将生成在 `target/site/surefire-report.html`

## 测试覆盖率

查看测试覆盖率（需要配置 JaCoCo 插件）:
```bash
mvn test jacoco:report
```

覆盖率报告将生成在 `target/site/jacoco/index.html`

## 测试最佳实践

### 1. 集成测试注意事项
- 集成测试会启动完整的 Spring Boot 应用上下文
- 测试之间共享同一个 P2PService 实例
- 测试执行顺序可能影响结果（特别是连接测试）
- 确保端口 9091 未被占用

### 2. 单元测试注意事项
- 单元测试独立运行，不依赖 Spring 容器
- 每个测试方法应该相互独立
- 使用 @BeforeEach 进行初始化
- 使用 @AfterEach 进行清理

### 3. 测试数据
- 使用有意义的测试数据
- 避免硬编码魔法数字
- 测试边界条件和异常情况
- 验证错误处理逻辑

## 常见问题

### Q1: 测试失败：端口被占用
**解决方案**: 
```bash
# 查找占用端口的进程
lsof -i :9091

# 杀死进程
kill -9 <PID>
```

### Q2: 集成测试超时
**解决方案**:
- 增加测试超时时间
- 检查网络连接
- 验证防火墙设置

### Q3: Node ID 不一致
**解决方案**:
- 这是正常的，每次启动都会生成新的随机 Node ID
- 如果需要固定的 Node ID，可以在配置中设置

## 持续集成

在 CI/CD 管道中运行测试：

```yaml
# .github/workflows/test.yml
name: Test
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Set up JDK
        uses: actions/setup-java@v2
        with:
          java-version: '25'
      - name: Run tests
        run: mvn test
```

## 扩展测试

如需添加更多测试，请遵循以下原则：

1. **命名规范**: 测试方法以 `test` 开头，描述测试内容
2. **注解使用**: 使用 `@DisplayName` 提供可读的测试描述
3. **断言清晰**: 使用明确的断言消息
4. **独立性**: 每个测试应该独立运行
5. **覆盖全面**: 包括正常情况、边界情况和异常情况

## 联系

如有测试相关问题，请联系开发团队。
