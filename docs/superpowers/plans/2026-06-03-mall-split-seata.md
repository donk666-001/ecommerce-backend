# 商城模块拆分 + Seata 分布式事务实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 ec-product 中的购物车/订单/物流/退款代码迁移至 ec-order，实现 ec-payment 支付流水服务，并用 Seata AT 模式保证下单/支付/退款三个跨服务操作的数据一致性。

**Architecture:** ec-order 通过 Feign 调用 ec-product 扣减库存、调用 ec-payment 创建支付流水，三个操作均用 `@GlobalTransactional` 包裹，Seata Server 通过 Nacos 注册发现，每个数据库建 `undo_log` 表支持 AT 自动回滚。

**Tech Stack:** Spring Boot 4.0.6 / Spring Cloud Alibaba 2025.1.0.0 / Seata AT / OpenFeign / MyBatis-Plus / JPA / RocketMQ / MySQL 3307

---

## 文件结构总览

### 新增文件

```
ec-api/ec-api-product/src/main/java/cn/ppsnav/api/product/
  client/ProductInternalClient.java
  dto/ProductBasicDTO.java

ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/
  client/PaymentInternalClient.java
  dto/CreatePaymentDTO.java
  dto/CreateRefundDTO.java
  dto/PaymentDTO.java

ec-services/ec-product/src/main/java/cn/ppsnav/product/
  controller/ProductInternalController.java          ← 内部库存接口

ec-services/ec-payment/src/main/java/cn/ppsnav/payment/
  model/entity/Payment.java
  model/entity/PaymentRefund.java
  model/dto/CreatePaymentDTO.java
  model/dto/CreateRefundDTO.java
  mapper/PaymentMapper.java
  mapper/PaymentRefundMapper.java
  service/PaymentService.java
  service/impl/PaymentServiceImpl.java
  controller/PaymentInternalController.java

ec-services/ec-order/src/main/java/cn/ppsnav/order/
  （购物车、订单、物流、退款、MQ 全部迁入，共约 40 个文件，包名由 cn.ppsnav.product 改为 cn.ppsnav.order）
```

### 修改文件

```
ec-services/ec-product/src/main/java/cn/ppsnav/product/service/ProductService.java       ← 新增 deductStock/restoreStock
ec-services/ec-product/src/main/java/cn/ppsnav/product/service/impl/ProductServiceImpl.java ← 实现库存扣减
ec-services/ec-product/pom.xml                                                              ← 新增 Seata
ec-services/ec-product/src/main/resources/application-dev.yaml                             ← Seata 配置
ec-services/ec-payment/pom.xml                                                              ← 补全依赖
ec-services/ec-payment/src/main/java/cn/ppsnav/payment/PaymentApplication.java             ← 加注解
ec-services/ec-order/pom.xml                                                                ← 补全依赖
ec-services/ec-order/src/main/resources/application.yaml（新建）
ec-services/ec-order/src/main/resources/application-dev.yaml（新建）
ec-gateway/src/main/resources/application-dev.yaml                                         ← 路由更新
```

### 删除文件（Task 10 统一处理）

```
ec-services/ec-product/src/main/java/cn/ppsnav/product/
  controller/{Cart,Order,OrderLogistics,OrderRefund}Controller.java
  mapper/{Cart,Order,OrderItem,OrderLogistics,OrderLogisticsDetail,OrderRefund}Mapper.java
  model/dto/{Cart,CreateOrder,Order,Refund,Ship,UpdateLogistics,OrderEvent,LogisticsEvent}*.java
  model/entity/{Cart,Order,OrderItem,OrderLogistics,OrderLogisticsDetail,OrderRefund}.java
  model/vo/{Cart,Order,OrderLogistics,OrderRefund}*.java
  model/enums/{Logistics,OrderRefund 相关枚举}
  service/{Cart,Order,OrderLogistics,OrderRefund}Service.java
  service/impl/{Cart,Order,OrderLogistics,OrderRefund}ServiceImpl.java
  mq/（整个目录）
  config/RocketMQConfig.java
```

---

## Task 1: 建 undo_log 表 + 记录 Seata Server 启动方式

**Files:**
- 执行 SQL：`ec_product` / `ec_order` / `ec_payment` 三个库

> **前提**：本任务只需执行 SQL，Seata Server 使用 standalone 模式本地启动（见步骤 3），无需额外文件。

- [ ] **Step 1: 在 ec_product 库建 undo_log 表**

连接 MySQL（端口 3307），执行：

```sql
USE ec_product;
CREATE TABLE IF NOT EXISTS undo_log (
    branch_id     BIGINT       NOT NULL COMMENT 'branch transaction id',
    xid           VARCHAR(128) NOT NULL COMMENT 'global transaction id',
    context       VARCHAR(128) NOT NULL COMMENT 'undo_log context',
    rollback_info LONGBLOB     NOT NULL COMMENT 'rollback info',
    log_status    INT          NOT NULL COMMENT '0:normal status;1:defense status',
    log_created   DATETIME(6)  NOT NULL COMMENT 'create datetime',
    log_modified  DATETIME(6)  NOT NULL COMMENT 'modify datetime',
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4;
```

- [ ] **Step 2: 在 ec_order 库建 undo_log 表**

```sql
USE ec_order;
-- 若库不存在则先建库
CREATE DATABASE IF NOT EXISTS ec_order CHARACTER SET utf8mb4;
USE ec_order;
CREATE TABLE IF NOT EXISTS undo_log (
    branch_id     BIGINT       NOT NULL,
    xid           VARCHAR(128) NOT NULL,
    context       VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB     NOT NULL,
    log_status    INT          NOT NULL,
    log_created   DATETIME(6)  NOT NULL,
    log_modified  DATETIME(6)  NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4;
```

- [ ] **Step 3: 在 ec_payment 库建 undo_log 表**

```sql
CREATE DATABASE IF NOT EXISTS ec_payment CHARACTER SET utf8mb4;
USE ec_payment;
CREATE TABLE IF NOT EXISTS undo_log (
    branch_id     BIGINT       NOT NULL,
    xid           VARCHAR(128) NOT NULL,
    context       VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB     NOT NULL,
    log_status    INT          NOT NULL,
    log_created   DATETIME(6)  NOT NULL,
    log_modified  DATETIME(6)  NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4;
```

- [ ] **Step 4: 下载并启动 Seata Server（standalone + nacos 注册）**

从 https://github.com/apache/incubator-seata/releases 下载 `seata-server-2.x.x.zip`，解压后编辑 `conf/application.yml`：

```yaml
server:
  port: 7091
spring:
  application:
    name: seata-server
seata:
  config:
    type: nacos
    nacos:
      server-addr: 127.0.0.1:8848
      namespace: ""
      group: SEATA_GROUP
      data-id: seataServer.properties
      username: nacos
      password: "123456"
  registry:
    type: nacos
    nacos:
      application: seata-server
      server-addr: 127.0.0.1:8848
      group: SEATA_GROUP
      namespace: ""
      username: nacos
      password: "123456"
  store:
    mode: db
    db:
      datasource: druid
      db-type: mysql
      driver-class-name: com.mysql.cj.jdbc.Driver
      url: jdbc:mysql://127.0.0.1:3307/seata?useSSL=false&serverTimezone=Asia/Shanghai
      user: root
      password: "123456"
```

在 MySQL（3307）建 `seata` 库，执行官方建表 SQL（`script/server/db/mysql.sql`）。

启动：`bin/seata-server.sh` 或 Windows 下 `bin\seata-server.bat`。

- [ ] **Step 5: 在 Nacos 推送 Seata 公共配置**

Nacos 控制台（http://localhost:8848）→ 配置管理 → 新建配置：

- Data ID: `seataServer.properties`
- Group: `SEATA_GROUP`
- 内容：

```properties
service.vgroupMapping.ec-mall-tx-group=default
store.mode=db
store.db.datasource=druid
store.db.dbType=mysql
store.db.driverClassName=com.mysql.cj.jdbc.Driver
store.db.url=jdbc:mysql://127.0.0.1:3307/seata?useSSL=false&serverTimezone=Asia/Shanghai
store.db.user=root
store.db.password=123456
```

- [ ] **Step 6: 验证 Seata Server 启动**

访问 http://localhost:7091，能看到 Seata Server 控制台即成功。

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "chore(seata): 建立 undo_log 表结构（见 Task 1 说明）"
```

---

## Task 2: ec-product 新增库存扣减接口 + Seata 依赖

**Files:**
- Modify: `ec-services/ec-product/src/main/java/cn/ppsnav/product/service/ProductService.java`
- Modify: `ec-services/ec-product/src/main/java/cn/ppsnav/product/service/impl/ProductServiceImpl.java`
- Create: `ec-services/ec-product/src/main/java/cn/ppsnav/product/controller/ProductInternalController.java`
- Create: `ec-services/ec-product/src/test/java/cn/ppsnav/product/service/ProductServiceImplTest.java`
- Modify: `ec-services/ec-product/pom.xml`
- Modify: `ec-services/ec-product/src/main/resources/application-dev.yaml`

- [ ] **Step 1: 写失败测试（库存扣减校验）**

创建 `ec-services/ec-product/src/test/java/cn/ppsnav/product/service/ProductServiceImplTest.java`：

```java
package cn.ppsnav.product.service;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.ProductMapper;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.service.impl.ProductServiceImpl;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void deductStock_商品不存在_抛出异常() {
        when(productMapper.selectById(99L)).thenReturn(null);
        assertThrows(BusinessException.class,
                () -> productService.deductStock(99L, 1));
    }

    @Test
    void deductStock_库存不足_抛出异常() {
        Product p = new Product();
        p.setId(1L);
        p.setStock(0);
        p.setStatus(1);
        when(productMapper.selectById(1L)).thenReturn(p);
        // update 返回 0 表示库存不足（CAS 失败）
        when(productMapper.update(any(LambdaUpdateWrapper.class))).thenReturn(0);
        assertThrows(BusinessException.class,
                () -> productService.deductStock(1L, 5));
    }
}
```

- [ ] **Step 2: 运行测试，确认失败**

```bash
mvn test -pl ec-services/ec-product -Dtest=ProductServiceImplTest -q
```

期望：FAIL（`deductStock` 方法不存在）

- [ ] **Step 3: ProductService 接口新增方法**

在 `ProductService.java` 末尾追加：

```java
/**
 * 扣减库存（参与全局事务，使用乐观更新保证并发安全）
 */
void deductStock(Long productId, Integer quantity);

/**
 * 还原库存（订单取消/Seata 回滚补偿）
 */
void restoreStock(Long productId, Integer quantity);
```

- [ ] **Step 4: ProductServiceImpl 实现库存方法**

在 `ProductServiceImpl.java` 中新增（在类末尾）：

```java
@Override
@Transactional(rollbackFor = Exception.class)
public void deductStock(Long productId, Integer quantity) {
    Product product = getById(productId);
    if (product == null || product.getDeletedAt() != null) {
        throw new BusinessException(404, "商品不存在");
    }
    if (product.getStatus() != 1) {
        throw new BusinessException(400, "商品已下架");
    }
    // 乐观更新：WHERE stock >= quantity，防止超卖
    boolean updated = lambdaUpdate()
            .eq(Product::getId, productId)
            .ge(Product::getStock, quantity)
            .setSql("stock = stock - " + quantity)
            .setSql("sold_count = sold_count + " + quantity)
            .update();
    if (!updated) {
        throw new BusinessException(400, "库存不足");
    }
}

@Override
@Transactional(rollbackFor = Exception.class)
public void restoreStock(Long productId, Integer quantity) {
    Product product = getById(productId);
    if (product == null || product.getDeletedAt() != null) {
        throw new BusinessException(404, "商品不存在");
    }
    lambdaUpdate()
            .eq(Product::getId, productId)
            .setSql("stock = stock + " + quantity)
            .setSql("sold_count = sold_count - " + quantity)
            .update();
}
```

- [ ] **Step 5: 运行测试，确认通过**

```bash
mvn test -pl ec-services/ec-product -Dtest=ProductServiceImplTest -q
```

期望：PASS

- [ ] **Step 6: 创建 ProductInternalController**

创建 `ec-services/ec-product/src/main/java/cn/ppsnav/product/controller/ProductInternalController.java`：

```java
package cn.ppsnav.product.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.product.model.entity.Product;
import cn.ppsnav.product.model.vo.ProductVO;
import cn.ppsnav.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 商品内部接口（仅供服务间 Feign 调用，网关不对外暴露 /internal/**）
 */
@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
@Tag(name = "商品内部接口", description = "服务间 Feign 调用专用，不对外暴露")
public class ProductInternalController {

    private final ProductService productService;

    @GetMapping("/{id}")
    @Operation(summary = "查询商品基本信息", description = "加购时 ec-order 验证商品状态与价格")
    public Result<ProductVO> getProduct(
            @Parameter(description = "商品ID", example = "1") @PathVariable Long id) {
        Product product = productService.getById(id);
        if (product == null || product.getDeletedAt() != null) {
            return Result.fail(404, "商品不存在");
        }
        return Result.success(new ProductVO(product));
    }

    @PostMapping("/{id}/deduct-stock")
    @Operation(summary = "扣减库存", description = "下单时调用，参与 Seata 全局事务")
    public Result<Void> deductStock(
            @Parameter(description = "商品ID", example = "1") @PathVariable Long id,
            @Parameter(description = "扣减数量", example = "2") @RequestParam Integer quantity) {
        productService.deductStock(id, quantity);
        return Result.success(null);
    }

    @PostMapping("/{id}/restore-stock")
    @Operation(summary = "还原库存", description = "订单取消时调用")
    public Result<Void> restoreStock(
            @Parameter(description = "商品ID", example = "1") @PathVariable Long id,
            @Parameter(description = "还原数量", example = "2") @RequestParam Integer quantity) {
        productService.restoreStock(id, quantity);
        return Result.success(null);
    }
}
```

- [ ] **Step 7: ec-product pom.xml 新增 Seata 依赖**

在 `ec-services/ec-product/pom.xml` 的 `<dependencies>` 末尾追加：

```xml
<!-- Seata 分布式事务 AT 模式 -->
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-seata</artifactId>
</dependency>
```

- [ ] **Step 8: application-dev.yaml 新增 Seata 配置**

在 `ec-services/ec-product/src/main/resources/application-dev.yaml` 末尾追加：

```yaml
# Seata 分布式事务配置
seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: ec-mall-tx-group
  registry:
    type: nacos
    nacos:
      server-addr: localhost:8848
      group: SEATA_GROUP
      username: nacos
      password: "123456"
  config:
    type: nacos
    nacos:
      server-addr: localhost:8848
      group: SEATA_GROUP
      username: nacos
      password: "123456"
```

- [ ] **Step 9: 编译验证**

```bash
mvn compile -pl ec-services/ec-product -am -q
```

期望：BUILD SUCCESS

- [ ] **Step 10: Commit**

```bash
git add ec-services/ec-product/
git commit -m "feat(product): 新增库存扣减内部接口 + Seata 配置"
```

---

## Task 3: ec-api-product 新增 ProductInternalClient

**Files:**
- Create: `ec-api/ec-api-product/src/main/java/cn/ppsnav/api/product/dto/ProductBasicDTO.java`
- Create: `ec-api/ec-api-product/src/main/java/cn/ppsnav/api/product/client/ProductInternalClient.java`

- [ ] **Step 1: 创建 ProductBasicDTO**

创建 `ec-api/ec-api-product/src/main/java/cn/ppsnav/api/product/dto/ProductBasicDTO.java`：

```java
package cn.ppsnav.api.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 商品基本信息（内部 Feign 调用返回）
 */
@Data
@Schema(description = "商品基本信息")
public class ProductBasicDTO {

    @Schema(description = "商品ID", example = "1")
    private Long id;

    @Schema(description = "商品名称", example = "黄芪饮片")
    private String name;

    @Schema(description = "商品图片")
    private String image;

    @Schema(description = "折扣价", example = "39.90")
    private BigDecimal discountPrice;

    @Schema(description = "库存数量", example = "100")
    private Integer stock;

    @Schema(description = "状态：1=上架 0=下架", example = "1")
    private Integer status;
}
```

- [ ] **Step 2: 创建 ProductInternalClient**

创建 `ec-api/ec-api-product/src/main/java/cn/ppsnav/api/product/client/ProductInternalClient.java`：

```java
package cn.ppsnav.api.product.client;

import cn.ppsnav.api.product.dto.ProductBasicDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 商品服务内部 Feign 客户端（供 ec-order 调用）
 */
@FeignClient(name = "ec-product", path = "/internal/products")
public interface ProductInternalClient {

    /**
     * 查询商品基本信息（加购时验证）
     */
    @GetMapping("/{id}")
    Result<ProductBasicDTO> getProduct(@PathVariable("id") Long id);

    /**
     * 扣减库存（下单时调用，参与 Seata 全局事务）
     */
    @PostMapping("/{id}/deduct-stock")
    Result<Void> deductStock(@PathVariable("id") Long id, @RequestParam("quantity") Integer quantity);

    /**
     * 还原库存（订单取消时调用）
     */
    @PostMapping("/{id}/restore-stock")
    Result<Void> restoreStock(@PathVariable("id") Long id, @RequestParam("quantity") Integer quantity);
}
```

- [ ] **Step 3: 编译验证**

```bash
mvn compile -pl ec-api/ec-api-product -am -q
```

期望：BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add ec-api/ec-api-product/
git commit -m "feat(api-product): 新增 ProductInternalClient Feign 接口"
```

---

## Task 4: ec-payment 全新实现

**Files:**
- Modify: `ec-services/ec-payment/pom.xml`
- Modify: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/PaymentApplication.java`
- Create: `ec-services/ec-payment/src/main/resources/application.yaml`
- Create: `ec-services/ec-payment/src/main/resources/application-dev.yaml`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/entity/Payment.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/entity/PaymentRefund.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/dto/CreatePaymentDTO.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/dto/CreateRefundDTO.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/mapper/PaymentMapper.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/mapper/PaymentRefundMapper.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/service/PaymentService.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/service/impl/PaymentServiceImpl.java`
- Create: `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/controller/PaymentInternalController.java`
- Create: `ec-services/ec-payment/src/test/java/cn/ppsnav/payment/service/PaymentServiceImplTest.java`

- [ ] **Step 1: 补全 ec-payment pom.xml**

将 `ec-services/ec-payment/pom.xml` 的 `<dependencies>` 替换为：

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    </dependency>
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-common-core</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-common-security</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-common-mybatis</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-api-payment</artifactId>
    </dependency>
    <!-- Seata 分布式事务 AT 模式 -->
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-seata</artifactId>
    </dependency>
    <!-- Jackson JSR310 -->
    <dependency>
        <groupId>com.fasterxml.jackson.datatype</groupId>
        <artifactId>jackson-datatype-jsr310</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

- [ ] **Step 2: 创建 application.yaml**

创建 `ec-services/ec-payment/src/main/resources/application.yaml`：

```yaml
server:
  port: 8086

spring:
  application:
    name: ec-payment
  profiles:
    active: dev
```

- [ ] **Step 3: 创建 application-dev.yaml**

创建 `ec-services/ec-payment/src/main/resources/application-dev.yaml`：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        username: nacos
        password: "123456"
  datasource:
    url: jdbc:mysql://localhost:3307/ec_payment?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true
    username: root
    password: "123456"
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: create
    show-sql: false
    open-in-view: false

mybatis-plus:
  type-aliases-package: cn.ppsnav.payment.model.entity
  configuration:
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      id-type: auto

seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: ec-mall-tx-group
  registry:
    type: nacos
    nacos:
      server-addr: localhost:8848
      group: SEATA_GROUP
      username: nacos
      password: "123456"
  config:
    type: nacos
    nacos:
      server-addr: localhost:8848
      group: SEATA_GROUP
      username: nacos
      password: "123456"

logging:
  level:
    web: warn
```

- [ ] **Step 4: 创建 Payment 实体**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/entity/Payment.java`：

```java
package cn.ppsnav.payment.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水实体
 */
@Data
@Accessors(chain = true)
@Entity
@Table(name = "payment")
@TableName("payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 关联订单ID */
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    /** 订单号 */
    @Column(name = "order_no", nullable = false, length = 64)
    private String orderNo;

    /** 支付金额 */
    @Column(name = "amount", precision = 10, scale = 2, nullable = false)
    private BigDecimal amount;

    /** 支付方式：1=微信 2=支付宝 */
    @Column(name = "payment_type", nullable = false)
    private Integer paymentType;

    /** 状态：0=待支付 1=成功 2=失败 */
    @Column(name = "status", nullable = false)
    private Integer status = 0;

    /** 第三方支付流水号（模拟） */
    @Column(name = "trade_no", length = 128)
    private String tradeNo;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 5: 创建 PaymentRefund 实体**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/entity/PaymentRefund.java`：

```java
package cn.ppsnav.payment.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款流水实体
 */
@Data
@Accessors(chain = true)
@Entity
@Table(name = "payment_refund")
@TableName("payment_refund")
public class PaymentRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** 关联支付流水ID */
    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    /** 关联订单ID */
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    /** 退款金额 */
    @Column(name = "refund_amount", precision = 10, scale = 2, nullable = false)
    private BigDecimal refundAmount;

    /** 状态：0=待处理 1=成功 2=失败 */
    @Column(name = "status", nullable = false)
    private Integer status = 0;

    /** 退款流水号（模拟） */
    @Column(name = "refund_no", length = 128)
    private String refundNo;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 6: 创建 Mapper**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/mapper/PaymentMapper.java`：

```java
package cn.ppsnav.payment.mapper;

import cn.ppsnav.payment.model.entity.Payment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** 支付流水 Mapper */
@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {}
```

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/mapper/PaymentRefundMapper.java`：

```java
package cn.ppsnav.payment.mapper;

import cn.ppsnav.payment.model.entity.PaymentRefund;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** 退款流水 Mapper */
@Mapper
public interface PaymentRefundMapper extends BaseMapper<PaymentRefund> {}
```

- [ ] **Step 7: 创建 DTO**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/dto/CreatePaymentDTO.java`：

```java
package cn.ppsnav.payment.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 创建支付流水请求 */
@Data
@Schema(description = "创建支付流水请求")
public class CreatePaymentDTO {

    @NotNull
    @Schema(description = "订单ID", example = "1")
    private Long orderId;

    @NotNull
    @Schema(description = "订单号", example = "ORD20260101120000001")
    private String orderNo;

    @NotNull
    @Schema(description = "支付金额", example = "99.00")
    private BigDecimal amount;

    @NotNull
    @Schema(description = "支付方式：1=微信 2=支付宝", example = "1")
    private Integer paymentType;
}
```

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/model/dto/CreateRefundDTO.java`：

```java
package cn.ppsnav.payment.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 创建退款流水请求 */
@Data
@Schema(description = "创建退款流水请求")
public class CreateRefundDTO {

    @NotNull
    @Schema(description = "支付流水ID", example = "1")
    private Long paymentId;

    @NotNull
    @Schema(description = "订单ID", example = "1")
    private Long orderId;

    @NotNull
    @Schema(description = "退款金额", example = "99.00")
    private BigDecimal refundAmount;
}
```

- [ ] **Step 8: 写失败测试**

创建 `ec-services/ec-payment/src/test/java/cn/ppsnav/payment/service/PaymentServiceImplTest.java`：

```java
package cn.ppsnav.payment.service;

import cn.ppsnav.payment.mapper.PaymentMapper;
import cn.ppsnav.payment.mapper.PaymentRefundMapper;
import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private PaymentRefundMapper paymentRefundMapper;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void createPayment_正常创建_返回支付DTO() {
        when(paymentMapper.insert(any())).thenReturn(1);

        CreatePaymentDTO dto = new CreatePaymentDTO();
        dto.setOrderId(1L);
        dto.setOrderNo("ORD20260101120000001");
        dto.setAmount(new BigDecimal("99.00"));
        dto.setPaymentType(1);

        var result = paymentService.createPayment(dto);
        assertNotNull(result);
        assertNotNull(result.getTradeNo());
    }
}
```

- [ ] **Step 9: 创建 PaymentService 接口**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/service/PaymentService.java`：

```java
package cn.ppsnav.payment.service;

import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.model.entity.Payment;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 支付服务接口
 */
public interface PaymentService extends IService<Payment> {

    /**
     * 创建支付流水（参与 Seata 全局事务）
     */
    Payment createPayment(CreatePaymentDTO dto);

    /**
     * 创建退款流水（参与 Seata 全局事务）
     */
    void createRefund(CreateRefundDTO dto);
}
```

- [ ] **Step 10: 创建 PaymentServiceImpl**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/service/impl/PaymentServiceImpl.java`：

```java
package cn.ppsnav.payment.service.impl;

import cn.ppsnav.payment.mapper.PaymentMapper;
import cn.ppsnav.payment.mapper.PaymentRefundMapper;
import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.model.entity.Payment;
import cn.ppsnav.payment.model.entity.PaymentRefund;
import cn.ppsnav.payment.service.PaymentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 支付服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl extends ServiceImpl<PaymentMapper, Payment> implements PaymentService {

    private final PaymentRefundMapper paymentRefundMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Payment createPayment(CreatePaymentDTO dto) {
        log.info("创建支付流水，订单号：{}", dto.getOrderNo());

        Payment payment = new Payment()
                .setOrderId(dto.getOrderId())
                .setOrderNo(dto.getOrderNo())
                .setAmount(dto.getAmount())
                .setPaymentType(dto.getPaymentType())
                .setStatus(1) // 模拟支付直接成功
                .setTradeNo(generateTradeNo());

        save(payment);
        log.info("支付流水创建成功，流水号：{}", payment.getTradeNo());
        return payment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createRefund(CreateRefundDTO dto) {
        log.info("创建退款流水，订单ID：{}", dto.getOrderId());

        PaymentRefund refund = new PaymentRefund()
                .setPaymentId(dto.getPaymentId())
                .setOrderId(dto.getOrderId())
                .setRefundAmount(dto.getRefundAmount())
                .setStatus(1) // 模拟退款直接成功
                .setRefundNo(generateRefundNo());

        paymentRefundMapper.insert(refund);
        log.info("退款流水创建成功，退款单号：{}", refund.getRefundNo());
    }

    /** 生成支付流水号 */
    private String generateTradeNo() {
        return "PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + (int)(Math.random() * 9000 + 1000);
    }

    /** 生成退款流水号 */
    private String generateRefundNo() {
        return "RFD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + (int)(Math.random() * 9000 + 1000);
    }
}
```

- [ ] **Step 11: 创建 PaymentInternalController**

创建 `ec-services/ec-payment/src/main/java/cn/ppsnav/payment/controller/PaymentInternalController.java`：

```java
package cn.ppsnav.payment.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.payment.model.dto.CreatePaymentDTO;
import cn.ppsnav.payment.model.dto.CreateRefundDTO;
import cn.ppsnav.payment.model.entity.Payment;
import cn.ppsnav.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 支付内部接口（仅供服务间 Feign 调用，网关不对外暴露 /internal/**）
 */
@RestController
@RequestMapping("/internal/payment")
@RequiredArgsConstructor
@Tag(name = "支付内部接口", description = "服务间 Feign 调用专用，不对外暴露")
public class PaymentInternalController {

    private final PaymentService paymentService;

    @PostMapping("/pay")
    @Operation(summary = "创建支付流水", description = "支付时 ec-order 调用，参与 Seata 全局事务")
    public Result<Payment> createPayment(@Valid @RequestBody CreatePaymentDTO dto) {
        Payment payment = paymentService.createPayment(dto);
        return Result.success(payment);
    }

    @PostMapping("/refund")
    @Operation(summary = "创建退款流水", description = "退款审核通过时 ec-order 调用，参与 Seata 全局事务")
    public Result<Void> createRefund(@Valid @RequestBody CreateRefundDTO dto) {
        paymentService.createRefund(dto);
        return Result.success(null);
    }
}
```

- [ ] **Step 12: 运行测试**

```bash
mvn test -pl ec-services/ec-payment -Dtest=PaymentServiceImplTest -q
```

期望：PASS

- [ ] **Step 13: 编译验证**

```bash
mvn compile -pl ec-services/ec-payment -am -q
```

期望：BUILD SUCCESS

- [ ] **Step 14: Commit**

```bash
git add ec-services/ec-payment/
git commit -m "feat(payment): 实现支付流水服务 + Seata 配置"
```

---

## Task 5: ec-api-payment 新增 PaymentInternalClient

**Files:**
- Create: `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/dto/CreatePaymentDTO.java`
- Create: `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/dto/CreateRefundDTO.java`
- Create: `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/dto/PaymentDTO.java`
- Create: `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/client/PaymentInternalClient.java`

- [ ] **Step 1: 创建 CreatePaymentDTO（api 层）**

创建 `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/dto/CreatePaymentDTO.java`：

```java
package cn.ppsnav.api.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/** 创建支付流水请求（Feign 调用契约） */
@Data
@Schema(description = "创建支付流水请求")
public class CreatePaymentDTO {

    @Schema(description = "订单ID", example = "1")
    private Long orderId;

    @Schema(description = "订单号", example = "ORD20260101120000001")
    private String orderNo;

    @Schema(description = "支付金额", example = "99.00")
    private BigDecimal amount;

    @Schema(description = "支付方式：1=微信 2=支付宝", example = "1")
    private Integer paymentType;
}
```

- [ ] **Step 2: 创建 CreateRefundDTO（api 层）**

创建 `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/dto/CreateRefundDTO.java`：

```java
package cn.ppsnav.api.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/** 创建退款流水请求（Feign 调用契约） */
@Data
@Schema(description = "创建退款流水请求")
public class CreateRefundDTO {

    @Schema(description = "支付流水ID", example = "1")
    private Long paymentId;

    @Schema(description = "订单ID", example = "1")
    private Long orderId;

    @Schema(description = "退款金额", example = "99.00")
    private BigDecimal refundAmount;
}
```

- [ ] **Step 3: 创建 PaymentDTO（api 层）**

创建 `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/dto/PaymentDTO.java`：

```java
package cn.ppsnav.api.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/** 支付流水结果（Feign 调用返回） */
@Data
@Schema(description = "支付流水")
public class PaymentDTO {

    @Schema(description = "支付流水ID", example = "1")
    private Long id;

    @Schema(description = "第三方流水号", example = "PAY20260101120000001234")
    private String tradeNo;

    @Schema(description = "状态：0=待支付 1=成功 2=失败", example = "1")
    private Integer status;

    @Schema(description = "实付金额", example = "99.00")
    private BigDecimal amount;
}
```

- [ ] **Step 4: 创建 PaymentInternalClient**

创建 `ec-api/ec-api-payment/src/main/java/cn/ppsnav/api/payment/client/PaymentInternalClient.java`：

```java
package cn.ppsnav.api.payment.client;

import cn.ppsnav.api.payment.dto.CreatePaymentDTO;
import cn.ppsnav.api.payment.dto.CreateRefundDTO;
import cn.ppsnav.api.payment.dto.PaymentDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 支付服务内部 Feign 客户端（供 ec-order 调用）
 */
@FeignClient(name = "ec-payment", path = "/internal/payment")
public interface PaymentInternalClient {

    /**
     * 创建支付流水（支付时调用，参与 Seata 全局事务）
     */
    @PostMapping("/pay")
    Result<PaymentDTO> createPayment(@RequestBody CreatePaymentDTO dto);

    /**
     * 创建退款流水（退款审核通过时调用，参与 Seata 全局事务）
     */
    @PostMapping("/refund")
    Result<Void> createRefund(@RequestBody CreateRefundDTO dto);
}
```

- [ ] **Step 5: 编译验证**

```bash
mvn compile -pl ec-api/ec-api-payment -am -q
```

期望：BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add ec-api/ec-api-payment/
git commit -m "feat(api-payment): 新增 PaymentInternalClient Feign 接口"
```

---

## Task 6: ec-order 迁移购物车代码

**目标：** 将 ec-product 中的 Cart 相关代码全部复制到 ec-order，修改包名，并将 `CartServiceImpl` 中对 `ProductService` 的直接依赖改为 Feign 调用。

**Files:**（全部在 `ec-services/ec-order/src/main/java/cn/ppsnav/order/` 下）
- Create: `model/entity/Cart.java`
- Create: `model/dto/CartDTO.java`
- Create: `model/dto/CartQuantityDTO.java`
- Create: `model/vo/CartItemVO.java`
- Create: `model/vo/CartSummaryVO.java`
- Create: `mapper/CartMapper.java`
- Create: `service/CartService.java`
- Create: `service/impl/CartServiceImpl.java`（关键修改：Feign 替换 ProductService）
- Create: `controller/CartController.java`

- [ ] **Step 1: 创建 ec-order 基础目录结构**

```bash
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/model/entity"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/model/dto"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/model/vo"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/model/enums"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/mapper"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/service/impl"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/controller"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/mq/producer"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/mq/consumer"
mkdir -p "ec-services/ec-order/src/main/java/cn/ppsnav/order/config"
mkdir -p "ec-services/ec-order/src/main/resources"
```

- [ ] **Step 2: 复制 Cart 实体、Mapper、DTO、VO（仅改包名）**

以下文件从 `ec-services/ec-product/src/main/java/cn/ppsnav/product/` 复制到 `ec-services/ec-order/src/main/java/cn/ppsnav/order/`，**仅将第一行 `package cn.ppsnav.product.` 改为 `package cn.ppsnav.order.`，其余不动**：

- `model/entity/Cart.java`
- `model/dto/CartDTO.java`
- `model/dto/CartQuantityDTO.java`
- `model/vo/CartItemVO.java`
- `model/vo/CartSummaryVO.java`
- `mapper/CartMapper.java`
- `service/CartService.java`
- `controller/CartController.java`

注意：这些文件中的 import 也需要将 `import cn.ppsnav.product.` 改为 `import cn.ppsnav.order.`（批量替换即可）。

- [ ] **Step 3: 创建 CartServiceImpl（关键修改：Feign 替换）**

创建 `ec-services/ec-order/src/main/java/cn/ppsnav/order/service/impl/CartServiceImpl.java`：

```java
package cn.ppsnav.order.service.impl;

import cn.ppsnav.api.product.client.ProductInternalClient;
import cn.ppsnav.api.product.dto.ProductBasicDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.mapper.CartMapper;
import cn.ppsnav.order.model.dto.CartDTO;
import cn.ppsnav.order.model.entity.Cart;
import cn.ppsnav.order.model.vo.CartItemVO;
import cn.ppsnav.order.model.vo.CartSummaryVO;
import cn.ppsnav.order.service.CartService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 购物车业务实现（ec-order 内，通过 Feign 查询商品信息）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    /** 通过 Feign 调用 ec-product 获取商品信息 */
    private final ProductInternalClient productInternalClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO addToCart(Long userId, CartDTO dto) {
        log.info("添加商品到购物车，用户ID：{}，商品ID：{}", userId, dto.getProductId());

        // 通过 Feign 验证商品
        Result<ProductBasicDTO> productResult = productInternalClient.getProduct(dto.getProductId());
        if (!productResult.isSuccess() || productResult.getData() == null) {
            throw new BusinessException(404, "商品不存在");
        }
        ProductBasicDTO product = productResult.getData();
        if (product.getStatus() != 1) {
            throw new BusinessException(400, "商品已下架");
        }

        Cart existingCart = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getProductId, dto.getProductId())
                .isNull(Cart::getDeletedAt)
                .one();

        if (existingCart != null) {
            int newQuantity = existingCart.getQuantity() + dto.getQuantity();
            BigDecimal subtotal = product.getDiscountPrice().multiply(BigDecimal.valueOf(newQuantity));
            lambdaUpdate()
                    .eq(Cart::getId, existingCart.getId())
                    .set(Cart::getQuantity, newQuantity)
                    .set(Cart::getSubtotal, subtotal)
                    .update();
            existingCart.setQuantity(newQuantity);
            existingCart.setSubtotal(subtotal);
            return new CartItemVO(existingCart);
        }

        Cart cart = new Cart()
                .setUserId(userId)
                .setProductId(dto.getProductId())
                .setProductName(product.getName())
                .setProductImage(product.getImage())
                .setPrice(product.getDiscountPrice())
                .setQuantity(dto.getQuantity())
                .setSubtotal(product.getDiscountPrice().multiply(BigDecimal.valueOf(dto.getQuantity())))
                .setSelected(1)
                .setStatus(1);

        save(cart);
        return new CartItemVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO updateQuantity(Long userId, Long cartId, Integer quantity) {
        if (quantity < 1) {
            throw new BusinessException(400, "数量至少为1");
        }
        Cart cart = getCartByIdAndUser(cartId, userId);

        // Feign 验证商品状态
        Result<ProductBasicDTO> productResult = productInternalClient.getProduct(cart.getProductId());
        if (!productResult.isSuccess() || productResult.getData() == null
                || productResult.getData().getStatus() != 1) {
            throw new BusinessException(400, "商品已失效");
        }

        BigDecimal subtotal = cart.getPrice().multiply(BigDecimal.valueOf(quantity));
        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getQuantity, quantity)
                .set(Cart::getSubtotal, subtotal)
                .update();
        if (!updated) {
            throw new BusinessException(500, "更新失败");
        }
        cart.setQuantity(quantity);
        cart.setSubtotal(subtotal);
        return new CartItemVO(cart);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCartItem(Long userId, Long cartId) {
        getCartByIdAndUser(cartId, userId);
        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();
        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCartItems(Long userId, List<Long> cartIds) {
        if (cartIds == null || cartIds.isEmpty()) return;
        for (Long cartId : cartIds) {
            getCartByIdAndUser(cartId, userId);
        }
        boolean updated = lambdaUpdate()
                .in(Cart::getId, cartIds)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();
        if (!updated) {
            throw new BusinessException(500, "删除失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearCart(Long userId) {
        lambdaUpdate()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .set(Cart::getDeletedAt, LocalDateTime.now())
                .update();
    }

    @Override
    public CartSummaryVO getCartSummary(Long userId) {
        List<Cart> carts = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .orderByDesc(Cart::getUpdatedAt)
                .list();

        List<CartItemVO> items = carts.stream().map(CartItemVO::new).collect(Collectors.toList());

        int totalQuantity = carts.stream()
                .filter(c -> c.getSelected() == 1 && c.getStatus() == 1)
                .mapToInt(Cart::getQuantity).sum();

        BigDecimal totalPrice = carts.stream()
                .filter(c -> c.getSelected() == 1 && c.getStatus() == 1)
                .map(Cart::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CartSummaryVO summary = new CartSummaryVO();
        summary.setItems(items);
        summary.setTotalQuantity(totalQuantity);
        summary.setTotalPrice(totalPrice);
        summary.setItemCount(carts.size());
        return summary;
    }

    @Override
    public List<CartItemVO> getCartItems(Long userId) {
        return lambdaQuery()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .orderByDesc(Cart::getUpdatedAt)
                .list()
                .stream().map(CartItemVO::new).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectCartItem(Long userId, Long cartId, Integer selected) {
        getCartByIdAndUser(cartId, userId);
        if (selected != 0 && selected != 1) {
            throw new BusinessException(400, "选中状态只能为0或1");
        }
        boolean updated = lambdaUpdate()
                .eq(Cart::getId, cartId)
                .set(Cart::getSelected, selected)
                .update();
        if (!updated) {
            throw new BusinessException(500, "操作失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectAll(Long userId, Integer selected) {
        if (selected != 0 && selected != 1) {
            throw new BusinessException(400, "选中状态只能为0或1");
        }
        lambdaUpdate()
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .set(Cart::getSelected, selected)
                .update();
    }

    private Cart getCartByIdAndUser(Long cartId, Long userId) {
        Cart cart = getById(cartId);
        if (cart == null || cart.getDeletedAt() != null) {
            throw new BusinessException(404, "购物车项不存在");
        }
        if (!cart.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作此购物车项");
        }
        return cart;
    }
}
```

- [ ] **Step 4: 编译 ec-order 验证**

```bash
mvn compile -pl ec-services/ec-order -am -q
```

期望：BUILD SUCCESS（此时 Order 相关类还未迁移，可能有缺失引用，先忽略 Order 部分）

- [ ] **Step 5: Commit**

```bash
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/model/entity/Cart.java
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/model/dto/CartDTO.java
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/model/dto/CartQuantityDTO.java
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/model/vo/CartItemVO.java
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/model/vo/CartSummaryVO.java
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/mapper/CartMapper.java
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/service/
git add ec-services/ec-order/src/main/java/cn/ppsnav/order/controller/CartController.java
git commit -m "feat(order): 迁移购物车模块，CartService 改用 Feign 调用 ec-product"
```

---

## Task 7: ec-order 迁移订单/物流/退款/MQ + @GlobalTransactional

**目标：** 迁移剩余代码，并在三个关键方法上加 `@GlobalTransactional`。

**Files:**（全部在 `ec-services/ec-order/src/main/java/cn/ppsnav/order/` 下）
- Create: `model/entity/Order.java`, `OrderItem.java`, `OrderLogistics.java`, `OrderLogisticsDetail.java`, `OrderRefund.java`
- Create: `model/dto/CreateOrderDTO.java`, `OrderQueryDTO.java`, `RefundApplyDTO.java`, `RefundAuditDTO.java`, `ShipOrderDTO.java`, `UpdateLogisticsDTO.java`, `OrderEventMessage.java`, `LogisticsEventMessage.java`
- Create: `model/vo/OrderVO.java`, `OrderItemVO.java`, `OrderLogisticsVO.java`, `OrderLogisticsDetailVO.java`, `OrderRefundVO.java`
- Create: `model/enums/LogisticsStatus.java`（若有其他枚举同样迁入）
- Create: `mapper/OrderMapper.java`, `OrderItemMapper.java`, `OrderLogisticsMapper.java`, `OrderLogisticsDetailMapper.java`, `OrderRefundMapper.java`
- Create: `service/OrderService.java`, `OrderLogisticsService.java`, `OrderRefundService.java`
- Create: `service/impl/OrderServiceImpl.java`（关键：`@GlobalTransactional` + Feign 扣库存 + Feign 支付）
- Create: `service/impl/OrderLogisticsServiceImpl.java`
- Create: `service/impl/OrderRefundServiceImpl.java`（关键：`@GlobalTransactional` + Feign 退款）
- Create: `controller/OrderController.java`, `OrderLogisticsController.java`, `OrderRefundController.java`
- Create: `mq/producer/OrderLogisticsProducer.java`
- Create: `mq/consumer/OrderEventConsumer.java`, `LogisticsEventConsumer.java`
- Create: `config/RocketMQConfig.java`

- [ ] **Step 0: 检查并补充 Order 实体的 paymentId 字段**

打开 `ec-services/ec-product/src/main/java/cn/ppsnav/product/model/entity/Order.java`，检查是否已有 `paymentId` 字段。若没有，在 `paymentType` 字段旁边新增：

```java
/** 支付流水ID（支付成功后存入，退款时用） */
@Column(name = "payment_id")
private Long paymentId;
```

JPA `ddl-auto: create` 会自动建列，无需手动改表。

- [ ] **Step 1: 复制实体、Mapper、DTO、VO、枚举（仅改包名）**

以下文件全部从 `ec-services/ec-product/src/main/java/cn/ppsnav/product/` 复制到 `ec-services/ec-order/src/main/java/cn/ppsnav/order/`，将 `package cn.ppsnav.product.` → `package cn.ppsnav.order.`，将所有 `import cn.ppsnav.product.` → `import cn.ppsnav.order.`：

**实体：**
- `model/entity/Order.java`（包含上方新增的 `paymentId` 字段）
- `model/entity/OrderItem.java`
- `model/entity/OrderLogistics.java`
- `model/entity/OrderLogisticsDetail.java`
- `model/entity/OrderRefund.java`

**DTO：**
- `model/dto/CreateOrderDTO.java`
- `model/dto/OrderQueryDTO.java`
- `model/dto/RefundApplyDTO.java`
- `model/dto/RefundAuditDTO.java`
- `model/dto/ShipOrderDTO.java`
- `model/dto/UpdateLogisticsDTO.java`
- `model/dto/OrderEventMessage.java`
- `model/dto/LogisticsEventMessage.java`

**VO：**
- `model/vo/OrderVO.java`
- `model/vo/OrderItemVO.java`
- `model/vo/OrderLogisticsVO.java`
- `model/vo/OrderLogisticsDetailVO.java`
- `model/vo/OrderRefundVO.java`

**枚举（若存在）：**
- `model/enums/LogisticsStatus.java`

**Mapper：**
- `mapper/OrderMapper.java`
- `mapper/OrderItemMapper.java`
- `mapper/OrderLogisticsMapper.java`
- `mapper/OrderLogisticsDetailMapper.java`
- `mapper/OrderRefundMapper.java`

**Service 接口：**
- `service/OrderService.java`
- `service/OrderLogisticsService.java`
- `service/OrderRefundService.java`

**Controller：**
- `controller/OrderController.java`
- `controller/OrderLogisticsController.java`
- `controller/OrderRefundController.java`

**MQ：**
- `mq/producer/OrderLogisticsProducer.java`
- `mq/consumer/OrderEventConsumer.java`
- `mq/consumer/LogisticsEventConsumer.java`
- `config/RocketMQConfig.java`

- [ ] **Step 2: 创建 OrderServiceImpl（加 @GlobalTransactional）**

创建 `ec-services/ec-order/src/main/java/cn/ppsnav/order/service/impl/OrderServiceImpl.java`：

```java
package cn.ppsnav.order.service.impl;

import cn.ppsnav.api.payment.client.PaymentInternalClient;
import cn.ppsnav.api.payment.dto.CreatePaymentDTO;
import cn.ppsnav.api.payment.dto.PaymentDTO;
import cn.ppsnav.api.product.client.ProductInternalClient;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.order.mapper.OrderItemMapper;
import cn.ppsnav.order.mapper.OrderMapper;
import cn.ppsnav.order.model.dto.CreateOrderDTO;
import cn.ppsnav.order.model.dto.OrderEventMessage;
import cn.ppsnav.order.model.dto.OrderQueryDTO;
import cn.ppsnav.order.model.entity.Cart;
import cn.ppsnav.order.model.entity.Order;
import cn.ppsnav.order.model.entity.OrderItem;
import cn.ppsnav.order.model.vo.OrderItemVO;
import cn.ppsnav.order.model.vo.OrderVO;
import cn.ppsnav.order.mq.producer.OrderLogisticsProducer;
import cn.ppsnav.order.service.CartService;
import cn.ppsnav.order.service.OrderLogisticsService;
import cn.ppsnav.order.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 */
@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final CartService cartService;
    private final OrderItemMapper orderItemMapper;
    private final OrderLogisticsService logisticsService;
    private final OrderLogisticsProducer orderLogisticsProducer;
    private final ProductInternalClient productInternalClient;
    private final PaymentInternalClient paymentInternalClient;

    public OrderServiceImpl(
            CartService cartService,
            OrderItemMapper orderItemMapper,
            @Lazy OrderLogisticsService logisticsService,
            OrderLogisticsProducer orderLogisticsProducer,
            ProductInternalClient productInternalClient,
            PaymentInternalClient paymentInternalClient) {
        this.cartService = cartService;
        this.orderItemMapper = orderItemMapper;
        this.logisticsService = logisticsService;
        this.orderLogisticsProducer = orderLogisticsProducer;
        this.productInternalClient = productInternalClient;
        this.paymentInternalClient = paymentInternalClient;
    }

    @Override
    @GlobalTransactional(name = "ec-mall-create-order", rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        log.info("创建订单，用户ID：{}", userId);

        if (dto.getCartIds() == null || dto.getCartIds().isEmpty()) {
            throw new BusinessException(400, "购物车项不能为空");
        }

        List<Cart> carts = cartService.lambdaQuery()
                .in(Cart::getId, dto.getCartIds())
                .eq(Cart::getUserId, userId)
                .isNull(Cart::getDeletedAt)
                .list();

        if (carts.isEmpty()) {
            throw new BusinessException(400, "购物车项不存在或已被删除");
        }

        // 按商品聚合扣减库存（同一商品可能多次加购，需合并数量）
        carts.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        Cart::getProductId,
                        java.util.stream.Collectors.summingInt(Cart::getQuantity)))
                .forEach((productId, quantity) -> {
                    Result<Void> result = productInternalClient.deductStock(productId, quantity);
                    if (!result.isSuccess()) {
                        throw new BusinessException(400, "商品库存不足，无法下单");
                    }
                    log.info("[Seata] 扣减库存成功，商品ID：{}，数量：{}", productId, quantity);
                });

        BigDecimal totalAmount = carts.stream()
                .map(Cart::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String orderNo = generateOrderNo();

        Order order = new Order()
                .setOrderNo(orderNo)
                .setUserId(userId)
                .setTotalAmount(totalAmount)
                .setPayAmount(totalAmount)
                .setFreightAmount(BigDecimal.ZERO)
                .setDiscountAmount(BigDecimal.ZERO)
                .setReceiverName(dto.getReceiverName())
                .setReceiverPhone(dto.getReceiverPhone())
                .setReceiverAddress(dto.getReceiverAddress())
                .setRemark(dto.getRemark())
                .setStatus(0); // 待付款

        save(order);

        for (Cart cart : carts) {
            OrderItem item = new OrderItem()
                    .setOrderId(order.getId())
                    .setProductId(cart.getProductId())
                    .setProductName(cart.getProductName())
                    .setProductImage(cart.getProductImage())
                    .setPrice(cart.getPrice())
                    .setQuantity(cart.getQuantity())
                    .setSubtotal(cart.getSubtotal());
            orderItemMapper.insert(item);
        }

        cartService.removeCartItems(userId, dto.getCartIds());

        try {
            OrderEventMessage mqMessage = new OrderEventMessage()
                    .setOrderNo(orderNo).setOrderId(order.getId())
                    .setUserId(userId).setTotalAmount(totalAmount);
            orderLogisticsProducer.sendOrderCreateEvent(mqMessage);
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，订单号：{}", orderNo, e);
        }

        log.info("[Seata] 订单创建成功，订单号：{}", orderNo);
        return buildOrderVO(order);
    }

    @Override
    @GlobalTransactional(name = "ec-mall-pay-order", rollbackFor = Exception.class)
    public void pay(Long userId, Long orderId, Integer paymentType) {
        log.info("支付订单，用户ID：{}，订单ID：{}", userId, orderId);

        Order order = getOrderByIdAndUser(orderId, userId);

        if (order.getStatus() != 0) {
            throw new BusinessException(400, "只有待付款的订单可以支付");
        }

        // 1. 本地更新订单状态（参与全局事务）
        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 1)
                .set(Order::getPaymentType, paymentType)
                .set(Order::getPaymentTime, LocalDateTime.now())
                .update();

        if (!updated) {
            throw new BusinessException(500, "支付失败");
        }

        // 2. Feign 调用 ec-payment 创建支付流水（参与全局事务）
        CreatePaymentDTO paymentDTO = new CreatePaymentDTO();
        paymentDTO.setOrderId(orderId);
        paymentDTO.setOrderNo(order.getOrderNo());
        paymentDTO.setAmount(order.getPayAmount());
        paymentDTO.setPaymentType(paymentType);

        Result<PaymentDTO> payResult = paymentInternalClient.createPayment(paymentDTO);
        if (!payResult.isSuccess()) {
            throw new BusinessException(500, "支付流水创建失败");
        }
        log.info("[Seata] 支付流水创建成功，流水号：{}", payResult.getData().getTradeNo());

        // 将支付流水 ID 存回 Order，退款时使用
        lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getPaymentId, payResult.getData().getId())
                .update();

        // 3. 创建初始物流记录（本地，不需要全局事务）
        try {
            logisticsService.createInitialLogistics(orderId);
        } catch (Exception e) {
            log.error("创建物流记录失败，订单ID：{}", orderId, e);
        }

        // 4. 发送 MQ 消息
        try {
            OrderEventMessage payMessage = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo()).setOrderId(orderId)
                    .setUserId(userId).setPayAmount(order.getPayAmount()).setStatus(1);
            orderLogisticsProducer.sendOrderPayEvent(payMessage);
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，订单号：{}", order.getOrderNo(), e);
        }

        log.info("[Seata] 支付成功，订单ID：{}", orderId);
    }

    // ======= 原 mockPay 保留兼容，内部调用 pay =======
    @Override
    public void mockPay(Long userId, Long orderId) {
        pay(userId, orderId, 1); // 1=微信支付（模拟）
    }

    @Override
    public OrderVO getOrderDetail(Long userId, Long orderId) {
        return buildOrderVO(getOrderByIdAndUser(orderId, userId));
    }

    @Override
    public OrderVO getOrderByOrderNo(Long userId, String orderNo) {
        Order order = lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getUserId, userId)
                .isNull(Order::getDeletedAt)
                .one();
        if (order == null) throw new BusinessException(404, "订单不存在");
        return buildOrderVO(order);
    }

    @Override
    public Page<OrderVO> listOrders(Long userId, OrderQueryDTO query) {
        Page<Order> pageParam = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .isNull(Order::getDeletedAt)
                .orderByDesc(Order::getCreatedAt);
        if (query.getStatus() != null) wrapper.eq(Order::getStatus, query.getStatus());

        Page<Order> result = page(pageParam, wrapper);
        Page<OrderVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(this::buildOrderVO).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long userId, Long orderId, String reason) {
        Order order = getOrderByIdAndUser(orderId, userId);
        if (order.getStatus() != 0) throw new BusinessException(400, "只有待付款的订单可以取消");
        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 4)
                .set(Order::getCancelTime, LocalDateTime.now())
                .set(Order::getCancelReason, reason)
                .update();
        if (!updated) throw new BusinessException(500, "取消失败");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceipt(Long userId, Long orderId) {
        Order order = getOrderByIdAndUser(orderId, userId);
        if (order.getStatus() != 2) throw new BusinessException(400, "只有已发货的订单可以确认收货");
        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getStatus, 3)
                .set(Order::getFinishTime, LocalDateTime.now())
                .update();
        if (!updated) throw new BusinessException(500, "操作失败");

        try {
            OrderEventMessage msg = new OrderEventMessage()
                    .setOrderNo(order.getOrderNo()).setOrderId(orderId)
                    .setUserId(userId).setStatus(3);
            orderLogisticsProducer.sendOrderCompleteEvent(msg);
        } catch (Exception e) {
            log.error("发送 MQ 消息失败，订单号：{}", order.getOrderNo(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long userId, Long orderId) {
        Order order = getOrderByIdAndUser(orderId, userId);
        if (order.getStatus() != 4 && order.getStatus() != 3) {
            throw new BusinessException(400, "只有已取消或已完成的订单可以删除");
        }
        boolean updated = lambdaUpdate()
                .eq(Order::getId, orderId)
                .set(Order::getDeletedAt, LocalDateTime.now())
                .update();
        if (!updated) throw new BusinessException(500, "删除失败");
    }

    private Order getOrderByIdAndUser(Long orderId, Long userId) {
        Order order = getById(orderId);
        if (order == null || order.getDeletedAt() != null) throw new BusinessException(404, "订单不存在");
        if (!order.getUserId().equals(userId)) throw new BusinessException(403, "无权访问此订单");
        return order;
    }

    private OrderVO buildOrderVO(Order order) {
        OrderVO vo = new OrderVO(order);
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, order.getId())
                        .isNull(OrderItem::getDeletedAt));
        vo.setItems(items.stream().map(OrderItemVO::new).collect(Collectors.toList()));
        return vo;
    }

    private String generateOrderNo() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "ORD" + ts + ((int)(Math.random() * 9000) + 1000);
    }
}
```

- [ ] **Step 3: 创建 OrderRefundServiceImpl（加 @GlobalTransactional）**

创建 `ec-services/ec-order/src/main/java/cn/ppsnav/order/service/impl/OrderRefundServiceImpl.java`：

```java
package cn.ppsnav.order.service.impl;

import cn.ppsnav.api.payment.client.PaymentInternalClient;
import cn.ppsnav.api.payment.dto.CreateRefundDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.order.mapper.OrderRefundMapper;
import cn.ppsnav.order.model.dto.RefundApplyDTO;
import cn.ppsnav.order.model.dto.RefundAuditDTO;
import cn.ppsnav.order.model.entity.Order;
import cn.ppsnav.order.model.entity.OrderRefund;
import cn.ppsnav.order.model.vo.OrderRefundVO;
import cn.ppsnav.order.service.OrderRefundService;
import cn.ppsnav.order.service.OrderService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 退款服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderRefundServiceImpl extends ServiceImpl<OrderRefundMapper, OrderRefund>
        implements OrderRefundService {

    private final OrderService orderService;
    private final PaymentInternalClient paymentInternalClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderRefundVO applyRefund(Long orderId, Long userId, RefundApplyDTO dto) {
        Order order = orderService.getById(orderId);
        if (order == null || order.getDeletedAt() != null) throw new BusinessException(404, "订单不存在");
        if (!order.getUserId().equals(userId)) throw new BusinessException(403, "无权操作此订单");
        if (order.getStatus() != 1 && order.getStatus() != 2) {
            throw new BusinessException(400, "只有已付款或已发货的订单可以申请退款");
        }
        long count = lambdaQuery()
                .eq(OrderRefund::getOrderId, orderId)
                .in(OrderRefund::getStatus, 0, 1, 2)
                .isNull(OrderRefund::getDeletedAt).count();
        if (count > 0) throw new BusinessException(400, "该订单已有进行中的退款申请");
        if (dto.getRefundAmount().compareTo(order.getPayAmount()) > 0) {
            throw new BusinessException(400, "退款金额不能超过实付金额");
        }

        OrderRefund refund = new OrderRefund()
                .setRefundNo(generateRefundNo()).setOrderId(orderId).setUserId(userId)
                .setRefundType(dto.getRefundType()).setRefundAmount(dto.getRefundAmount())
                .setReason(dto.getReason()).setDescription(dto.getDescription()).setStatus(0);
        save(refund);

        orderService.lambdaUpdate()
                .eq(Order::getId, orderId).set(Order::getStatus, 5).update();

        return new OrderRefundVO(refund);
    }

    @Override
    @GlobalTransactional(name = "ec-mall-audit-refund", rollbackFor = Exception.class)
    public void auditRefund(Long refundId, Long adminId, RefundAuditDTO dto) {
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) throw new BusinessException(404, "退款申请不存在");
        if (refund.getStatus() != 0) throw new BusinessException(400, "只有申请中的退款可以审核");

        LocalDateTime now = LocalDateTime.now();

        if (dto.getApproved()) {
            // 1. 本地：更新退款状态为已完成（参与全局事务）
            lambdaUpdate()
                    .eq(OrderRefund::getId, refundId)
                    .set(OrderRefund::getStatus, 3)
                    .set(OrderRefund::getAuditorId, adminId)
                    .set(OrderRefund::getAuditTime, now)
                    .set(OrderRefund::getAuditRemark, dto.getRemark())
                    .set(OrderRefund::getCompleteTime, now)
                    .update();

            // 2. 本地：更新订单状态为已退款（参与全局事务）
            orderService.lambdaUpdate()
                    .eq(Order::getId, refund.getOrderId())
                    .set(Order::getStatus, 6).update();

            // 3. Feign：创建退款流水（参与全局事务）
            // paymentId 在支付时已存入 Order.paymentId 字段
            Order order = orderService.getById(refund.getOrderId());
            CreateRefundDTO refundDTO = new CreateRefundDTO();
            refundDTO.setPaymentId(order.getPaymentId() != null ? order.getPaymentId() : 0L);
            refundDTO.setOrderId(refund.getOrderId());
            refundDTO.setRefundAmount(refund.getRefundAmount());

            var result = paymentInternalClient.createRefund(refundDTO);
            if (!result.isSuccess()) {
                throw new BusinessException(500, "退款流水创建失败");
            }
            log.info("[Seata] 退款流水创建成功，订单ID：{}", refund.getOrderId());
        } else {
            lambdaUpdate()
                    .eq(OrderRefund::getId, refundId)
                    .set(OrderRefund::getStatus, 4)
                    .set(OrderRefund::getAuditorId, adminId)
                    .set(OrderRefund::getAuditTime, now)
                    .set(OrderRefund::getAuditRemark, dto.getRemark())
                    .update();
            log.info("退款审核拒绝，退款ID：{}", refundId);
        }
    }

    @Override
    public OrderRefundVO getRefundDetail(Long refundId) {
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) throw new BusinessException(404, "退款申请不存在");
        return new OrderRefundVO(refund);
    }

    @Override
    public OrderRefundVO getRefundByRefundNo(String refundNo) {
        OrderRefund refund = lambdaQuery()
                .eq(OrderRefund::getRefundNo, refundNo)
                .isNull(OrderRefund::getDeletedAt).one();
        if (refund == null) throw new BusinessException(404, "退款申请不存在");
        return new OrderRefundVO(refund);
    }

    @Override
    public Page<OrderRefundVO> listUserRefunds(Long userId, Integer status, int page, int size) {
        Page<OrderRefund> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<OrderRefund>()
                .eq(OrderRefund::getUserId, userId)
                .isNull(OrderRefund::getDeletedAt)
                .orderByDesc(OrderRefund::getCreatedAt);
        if (status != null) wrapper.eq(OrderRefund::getStatus, status);
        Page<OrderRefund> result = page(pageParam, wrapper);
        Page<OrderRefundVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(OrderRefundVO::new).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    public Page<OrderRefundVO> listAllRefunds(Integer status, int page, int size) {
        Page<OrderRefund> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<OrderRefund>()
                .isNull(OrderRefund::getDeletedAt)
                .orderByDesc(OrderRefund::getCreatedAt);
        if (status != null) wrapper.eq(OrderRefund::getStatus, status);
        Page<OrderRefund> result = page(pageParam, wrapper);
        Page<OrderRefundVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(OrderRefundVO::new).collect(Collectors.toList()));
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelRefund(Long refundId, Long userId) {
        OrderRefund refund = getById(refundId);
        if (refund == null || refund.getDeletedAt() != null) throw new BusinessException(404, "退款申请不存在");
        if (!refund.getUserId().equals(userId)) throw new BusinessException(403, "无权操作此退款申请");
        if (refund.getStatus() != 0) throw new BusinessException(400, "只有申请中的退款可以取消");
        lambdaUpdate()
                .eq(OrderRefund::getId, refundId)
                .set(OrderRefund::getDeletedAt, LocalDateTime.now()).update();
        orderService.lambdaUpdate()
                .eq(Order::getId, refund.getOrderId()).set(Order::getStatus, 1).update();
    }

    private String generateRefundNo() {
        return "REF" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ((int)(Math.random() * 9000) + 1000);
    }
}
```

- [ ] **Step 4: 复制 OrderLogisticsServiceImpl（仅改包名）**

将 `ec-services/ec-product/src/main/java/cn/ppsnav/product/service/impl/OrderLogisticsServiceImpl.java` 复制到 `ec-services/ec-order/.../service/impl/`，将 `package cn.ppsnav.product.` → `package cn.ppsnav.order.`，将所有 `import cn.ppsnav.product.` → `import cn.ppsnav.order.`，逻辑不变（logistics 不涉及跨服务事务）。

- [ ] **Step 5: 补全 ec-order pom.xml**

将 `ec-services/ec-order/pom.xml` 的 `<dependencies>` 替换为：

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    </dependency>
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-openfeign</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-loadbalancer</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-common-core</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-common-security</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-common-mybatis</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-api-order</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-api-product</artifactId>
    </dependency>
    <dependency>
        <groupId>cn.ppsnav</groupId>
        <artifactId>ec-api-payment</artifactId>
    </dependency>
    <!-- RocketMQ -->
    <dependency>
        <groupId>org.apache.rocketmq</groupId>
        <artifactId>rocketmq-spring-boot-starter</artifactId>
        <version>2.3.0</version>
    </dependency>
    <!-- Seata 分布式事务 AT 模式 -->
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-seata</artifactId>
    </dependency>
    <!-- Jackson JSR310 -->
    <dependency>
        <groupId>com.fasterxml.jackson.datatype</groupId>
        <artifactId>jackson-datatype-jsr310</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

- [ ] **Step 6: 创建 ec-order application.yaml**

创建 `ec-services/ec-order/src/main/resources/application.yaml`：

```yaml
server:
  port: 8085

spring:
  application:
    name: ec-order
  profiles:
    active: dev
```

- [ ] **Step 7: 创建 ec-order application-dev.yaml**

创建 `ec-services/ec-order/src/main/resources/application-dev.yaml`：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
        username: nacos
        password: "123456"
  datasource:
    url: jdbc:mysql://localhost:3307/ec_order?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true
    username: root
    password: "123456"
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: create
    show-sql: false
    open-in-view: false

mybatis-plus:
  type-aliases-package: cn.ppsnav.order.model.entity
  configuration:
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      id-type: auto

rocketmq:
  name-server: localhost:9876
  producer:
    group: ec-order-producer-group
    send-message-timeout: 3000
    retry-times-when-send-failed: 2
    retry-times-when-send-async-failed: 2

seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: ec-mall-tx-group
  registry:
    type: nacos
    nacos:
      server-addr: localhost:8848
      group: SEATA_GROUP
      username: nacos
      password: "123456"
  config:
    type: nacos
    nacos:
      server-addr: localhost:8848
      group: SEATA_GROUP
      username: nacos
      password: "123456"

logging:
  level:
    web: warn
```

- [ ] **Step 8: 编译 ec-order 全量验证**

```bash
mvn compile -pl ec-services/ec-order -am -q
```

期望：BUILD SUCCESS

- [ ] **Step 9: Commit**

```bash
git add ec-services/ec-order/
git commit -m "feat(order): 迁移订单/物流/退款/MQ，下单与支付加 @GlobalTransactional"
```

---

## Task 8: ec-product 清理已迁移的代码

**目标：** 删除 ec-product 中所有属于购物车/订单/物流/退款/MQ 的代码，保留商品管理和客服系统。

- [ ] **Step 1: 删除购物车相关文件**

```bash
cd ec-services/ec-product/src/main/java/cn/ppsnav/product
rm controller/CartController.java
rm mapper/CartMapper.java
rm model/dto/CartDTO.java model/dto/CartQuantityDTO.java
rm model/entity/Cart.java
rm model/vo/CartItemVO.java model/vo/CartSummaryVO.java
rm service/CartService.java service/impl/CartServiceImpl.java
```

- [ ] **Step 2: 删除订单相关文件**

```bash
rm controller/OrderController.java
rm mapper/OrderMapper.java mapper/OrderItemMapper.java
rm model/dto/CreateOrderDTO.java model/dto/OrderQueryDTO.java model/dto/OrderEventMessage.java
rm model/entity/Order.java model/entity/OrderItem.java
rm model/vo/OrderVO.java model/vo/OrderItemVO.java
rm service/OrderService.java service/impl/OrderServiceImpl.java
```

- [ ] **Step 3: 删除物流相关文件**

```bash
rm controller/OrderLogisticsController.java
rm mapper/OrderLogisticsMapper.java mapper/OrderLogisticsDetailMapper.java
rm model/dto/ShipOrderDTO.java model/dto/UpdateLogisticsDTO.java model/dto/LogisticsEventMessage.java
rm model/entity/OrderLogistics.java model/entity/OrderLogisticsDetail.java
rm model/enums/LogisticsStatus.java
rm model/vo/OrderLogisticsVO.java model/vo/OrderLogisticsDetailVO.java
rm service/OrderLogisticsService.java service/impl/OrderLogisticsServiceImpl.java
```

- [ ] **Step 4: 删除退款相关文件**

```bash
rm controller/OrderRefundController.java
rm mapper/OrderRefundMapper.java
rm model/dto/RefundApplyDTO.java model/dto/RefundAuditDTO.java
rm model/entity/OrderRefund.java
rm model/vo/OrderRefundVO.java
rm service/OrderRefundService.java service/impl/OrderRefundServiceImpl.java
```

- [ ] **Step 5: 删除 MQ 相关文件**

```bash
rm -rf mq/
rm config/RocketMQConfig.java
```

同时在 `ec-services/ec-product/pom.xml` 中删除 RocketMQ 依赖（整个 rocketmq-spring-boot-starter `<dependency>` 块）。

- [ ] **Step 6: 编译 ec-product 验证**

```bash
mvn compile -pl ec-services/ec-product -am -q
```

期望：BUILD SUCCESS（仅保留商品、分类、客服相关代码）

- [ ] **Step 7: Commit**

```bash
git add -u ec-services/ec-product/
git commit -m "refactor(product): 清理已迁移至 ec-order 的购物车/订单/物流/退款/MQ 代码"
```

---

## Task 9: ec-gateway 路由更新

**Files:**
- Modify: `ec-gateway/src/main/resources/application-dev.yaml`

- [ ] **Step 1: 更新 ec-product 路由（移除 cart/orders/logistics/refunds）**

将 `ec-gateway/src/main/resources/application-dev.yaml` 中的 ec-product 路由从：

```yaml
- id: ec-product
  uri: lb://ec-product
  predicates:
    - Path=/products/**,/categories/**,/cart/**,/orders/**,/logistics/**,/refunds/**,/product/**
```

改为：

```yaml
- id: ec-product
  uri: lb://ec-product
  predicates:
    - Path=/products/**,/categories/**,/product/**,/customer-service/**
```

- [ ] **Step 2: 更新 ec-order 路由（增加 cart/logistics/refunds）**

将 ec-order 路由从：

```yaml
- id: ec-order
  uri: lb://ec-order
  predicates:
    - Path=/orders/**
```

改为：

```yaml
- id: ec-order
  uri: lb://ec-order
  predicates:
    - Path=/orders/**,/cart/**,/logistics/**,/refunds/**
```

> **注意：** `/internal/**` 路径**不要**加到任何路由中，网关默认不转发未匹配的路径，`/internal/**` 只能被同网络内的服务直接调用。

- [ ] **Step 3: 编译 ec-gateway 验证**

```bash
mvn compile -pl ec-gateway -am -q
```

期望：BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add ec-gateway/src/main/resources/application-dev.yaml
git commit -m "feat(gateway): 更新路由，cart/orders/logistics/refunds 指向 ec-order"
```

---

## Task 10: 集成验证（手动测试）

**目标：** 启动所有服务，逐步验证三个分布式事务场景的正确性和回滚行为。

- [ ] **Step 1: 按顺序启动服务**

```
1. MySQL (3307) + Nacos (8848) + RocketMQ (9876) + Seata Server (7091)
2. mvn spring-boot:run -pl ec-services/ec-product
3. mvn spring-boot:run -pl ec-services/ec-payment
4. mvn spring-boot:run -pl ec-services/ec-order
5. mvn spring-boot:run -pl ec-gateway
```

- [ ] **Step 2: 验证下单流程（@GlobalTransactional 场景 1）**

```bash
# 先登录获取 Token，然后：
# 加购
POST /cart/add  {"productId": 1, "quantity": 2}
# 下单
POST /orders  {"cartIds": [1], "receiverName": "张三", "receiverPhone": "13800138000", "receiverAddress": "北京市"}
```

期望：
- ec_order.t_order 有新记录
- ec_product.product.stock 减少 2
- ec_order.undo_log 和 ec_product.undo_log 事务提交后自动清空

- [ ] **Step 3: 验证下单回滚（库存为 0 时）**

将某商品 stock 改为 0，再次下单：

```bash
UPDATE product SET stock = 0 WHERE id = 1;
POST /orders  {"cartIds": [2], "receiverName": "李四", ...}
```

期望：
- 返回错误：`库存不足，无法下单`
- ec_order.t_order **无新记录**（Seata 已回滚）
- ec_product.product.stock 仍为 0

- [ ] **Step 4: 验证支付流程（@GlobalTransactional 场景 2）**

```bash
POST /orders/{orderId}/pay  {"paymentType": 1}
```

期望：
- ec_order.t_order 状态变为 1（已付款）
- ec_payment.payment 有新记录，status=1，tradeNo 不为空

- [ ] **Step 5: 验证退款流程（@GlobalTransactional 场景 3）**

```bash
POST /refunds/orders/{orderId}/apply  {"refundType": 1, "refundAmount": 99.00, "reason": "不想要了"}
POST /refunds/{refundId}/audit  {"approved": true, "remark": "同意"}
```

期望：
- ec_order.t_order_refund 状态变为 3（已完成）
- ec_order.t_order 状态变为 6（已退款）
- ec_payment.payment_refund 有新记录

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "test: 集成验证通过，三个 @GlobalTransactional 场景均正常回滚"
```
