# 商城模块拆分 + Seata 分布式事务 设计文档

**日期：** 2026-06-03  
**状态：** 待实现  
**涉及服务：** ec-product (8084) / ec-order (8085) / ec-payment (8086)

---

## 1. 背景与目标

当前 `ec-product` 服务承载了所有商城功能（商品、购物车、订单、物流、退款、客服），`ec-order` 和 `ec-payment` 均为空壳。本次改造目标：

1. 按领域职责将代码迁移到对应服务
2. 补充商品库存管理（stock 字段 + 扣减接口）
3. 实现 ec-payment 支付流水服务
4. 引入 Seata AT 模式保证跨服务操作的数据一致性

---

## 2. 服务边界

### 2.1 ec-product (8084) — 商品管理

**保留：**
- `Product`、`ProductCategory` 实体及全套 CRUD
- `ProductCustomerService`（WebSocket 客服系统，不动）

**新增：**
- `Product.stock` 字段（库存数量）
- 内部接口 `GET /internal/products/{id}` — 验证商品基本信息
- 内部接口 `POST /internal/products/{id}/deduct-stock` — 扣减库存（参与全局事务）
- 内部接口 `POST /internal/products/{id}/restore-stock` — 还原库存（取消订单时调用）
- `undo_log` 表（Seata AT 必需）

### 2.2 ec-order (8085) — 购物车 + 订单全链路

**从 ec-product 整体迁入：**

| 领域 | 迁入内容 |
|------|----------|
| 购物车 | Cart 实体、CartMapper、CartService、CartController、相关 DTO/VO |
| 订单 | Order、OrderItem 实体及全套 |
| 物流 | OrderLogistics、OrderLogisticsDetail 及全套 |
| 退款 | OrderRefund 及全套 |
| MQ | RocketMQConfig、OrderEventConsumer、LogisticsEventConsumer、OrderLogisticsProducer |

**关键改动：**

| 原实现 | 改动后 |
|--------|--------|
| `CartServiceImpl` 直接注入 `ProductService` 验证商品 | 改为 Feign 调用 `ec-product` `/internal/products/{id}` |
| `OrderServiceImpl.mockPay()` 在本地更新状态 | 改为 `@GlobalTransactional`，Feign 调 `ec-payment` 创建支付流水 |
| `OrderServiceImpl.createOrder()` 无库存扣减 | 改为 `@GlobalTransactional`，Feign 调 `ec-product` 扣减库存 |
| `OrderRefundServiceImpl` 无退款流水 | 改为 `@GlobalTransactional`，Feign 调 `ec-payment` 创建退款流水 |

**新增：**
- `undo_log` 表（Seata AT 必需）

### 2.3 ec-payment (8086) — 支付流水

**全新实现：**

实体：

| 实体 | 关键字段 |
|------|----------|
| `Payment` | orderId, orderNo, amount, paymentType(1微信/2支付宝), status(0待/1成功/2失败), tradeNo |
| `PaymentRefund` | paymentId, orderId, refundAmount, status(0待/1成功/2失败) |

内部接口（仅供服务间 Feign 调用，网关不对外暴露）：
- `POST /internal/payment/pay` — 创建支付流水（参与全局事务）
- `POST /internal/payment/refund` — 创建退款流水（参与全局事务）

**新增：**
- `undo_log` 表（Seata AT 必需）

---

## 3. ec-api 层更新

### ec-api-product 新增 `ProductInternalClient`

```java
@FeignClient(name = "ec-product", path = "/internal/products")
public interface ProductInternalClient {

    @GetMapping("/{id}")
    Result<ProductBasicDTO> getProduct(@PathVariable Long id);

    @PostMapping("/{id}/deduct-stock")
    Result<Void> deductStock(@PathVariable Long id, @RequestParam Integer quantity);

    @PostMapping("/{id}/restore-stock")
    Result<Void> restoreStock(@PathVariable Long id, @RequestParam Integer quantity);
}
```

新增 DTO：`ProductBasicDTO`（id, name, image, discountPrice, stock, status）

### ec-api-payment 新增 `PaymentInternalClient`

```java
@FeignClient(name = "ec-payment", path = "/internal/payment")
public interface PaymentInternalClient {

    @PostMapping("/pay")
    Result<PaymentDTO> createPayment(@RequestBody CreatePaymentDTO dto);

    @PostMapping("/refund")
    Result<Void> createRefund(@RequestBody CreateRefundDTO dto);
}
```

新增 DTO：`CreatePaymentDTO`（orderId, orderNo, amount, paymentType）、`CreateRefundDTO`（orderId, paymentId, refundAmount）、`PaymentDTO`（id, tradeNo, status）

---

## 4. Seata AT 接入方案

### 4.1 基础设施

- **Seata Server** 独立部署，注册到 Nacos（8848），使用 file 或 nacos 配置存储
- 三个数据库（ec_product / ec_order / ec_payment）各自建 `undo_log` 表：

```sql
CREATE TABLE undo_log (
    branch_id     BIGINT       NOT NULL COMMENT 'branch transaction id',
    xid           VARCHAR(128) NOT NULL COMMENT 'global transaction id',
    context       VARCHAR(128) NOT NULL COMMENT 'undo_log context',
    rollback_info LONGBLOB     NOT NULL COMMENT 'rollback info',
    log_status    INT          NOT NULL COMMENT '0:normal status; 1:defense status',
    log_created   DATETIME     NOT NULL COMMENT 'create datetime',
    log_modified  DATETIME     NOT NULL COMMENT 'modify datetime',
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COMMENT = 'AT transaction mode undo table';
```

- 三个服务 `pom.xml` 新增依赖（版本由 Spring Cloud Alibaba BOM 管理）：

```xml
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-seata</artifactId>
</dependency>
```

- 每个服务 `application.yml` 配置 Seata 数据源代理和事务分组：

```yaml
seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: ec-mall-tx-group
  registry:
    type: nacos
    nacos:
      server-addr: 127.0.0.1:8848
      group: SEATA_GROUP
  config:
    type: nacos
    nacos:
      server-addr: 127.0.0.1:8848
      group: SEATA_GROUP
```

### 4.2 三个分布式事务场景

#### 场景 1：下单（ec-order 发起）

```
OrderServiceImpl.createOrder()  ← @GlobalTransactional
  │
  ├─ 1. Feign → ec-product.deductStock(productId, quantity)   [ec_product undo_log]
  ├─ 2. 本地 insert t_order                                    [ec_order undo_log]
  ├─ 3. 本地 insert t_order_item                               [ec_order undo_log]
  └─ 4. 本地 软删除 t_cart
```

#### 场景 2：支付（ec-order 发起）

```
OrderServiceImpl.pay()  ← @GlobalTransactional
  │
  ├─ 1. 本地 update t_order set status=1                       [ec_order undo_log]
  └─ 2. Feign → ec-payment.createPayment(orderId, amount)      [ec_payment undo_log]
```

#### 场景 3：退款（ec-order 发起）

```
OrderRefundServiceImpl.auditRefund()  ← @GlobalTransactional
  │
  ├─ 1. 本地 update t_order_refund set status=已退款           [ec_order undo_log]
  ├─ 2. 本地 update t_order set status=已退款
  └─ 3. Feign → ec-payment.createRefund(paymentId, amount)     [ec_payment undo_log]
```

### 4.3 XID 传播

Seata xid 通过 HTTP 请求头 `TX_XID` 自动传播。需在 `FeignConfig` 中确保透传该请求头（Spring Cloud Alibaba Seata starter 默认已处理，确认 `feign.sentinel.enabled` 不影响即可）。

---

## 5. 完整下单数据流

```
前端 POST /api/orders
    │
    ▼
ec-gateway (JWT 验证，注入 userId 请求头)
    │
    ▼
ec-order OrderController.createOrder(userId, dto)
    │  @GlobalTransactional 开启全局事务
    │
    ├─ [Feign] ec-product /internal/products/{id}/deduct-stock  × N（每个购物车项一次）
    │   └─ ec-product 写 undo_log，UPDATE product SET stock = stock - quantity
    │   └─ 多次调用同属同一 xid 全局事务，任一失败全部回滚
    │
    ├─ [本地] INSERT INTO t_order (...)
    ├─ [本地] INSERT INTO t_order_item (...)
    └─ [本地] UPDATE t_cart SET deleted_at = now() WHERE id IN (...)
         │
         ▼ 全部成功 → Seata TC 提交，各库清理 undo_log
         ▼ 任意异常 → Seata TC 通知各 RM 读 undo_log 逆向回滚
```

---

## 6. 实现顺序建议

1. **基础设施**：部署 Seata Server，三库建 undo_log 表
2. **ec-product**：新增 stock 字段，实现内部接口，添加 Seata 配置
3. **ec-api-product**：新增 `ProductInternalClient` + DTO
4. **ec-payment**：新建 Payment/PaymentRefund 实体，实现内部接口，添加 Seata 配置
5. **ec-api-payment**：新增 `PaymentInternalClient` + DTO
6. **ec-order**：迁移所有代码，替换 ProductService 依赖为 Feign，三处加 `@GlobalTransactional`
7. **ec-gateway**：更新路由（ec-order、ec-payment 的对外路由，屏蔽 `/internal/**`）
8. **集成测试**：模拟各异常场景验证回滚
