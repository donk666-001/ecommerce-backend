# Docker分布式部署配置

## 📁 文件说明

### Docker Compose配置文件
- `docker-compose-server1.yaml` - 服务器1(112.74.58.181)配置
- `docker-compose-server2.yaml` - 服务器2(154.219.104.242)配置

### 部署脚本
- `deploy-server1.sh` - 服务器1自动部署脚本
- `deploy-server2.sh` - 服务器2自动部署脚本
- `打包上传.sh` - 本地打包和上传脚本(在本地执行)

### 数据库脚本
- `nacos-cluster-init.sql` - Nacos集群数据库初始化脚本

### 文档
- `部署说明.md` - 详细部署指南

---

## 🚀 快速开始

### 方式一: 使用自动化脚本(推荐)

#### 1. 在本地执行打包上传脚本

```bash
cd "/Users/shadowabyss/Desktop/softWare/code/02 java/e-commerce/resources/docker配置"
chmod +x *.sh
./打包上传.sh
```

此脚本会自动:
- ✅ 打包所有服务
- ✅ 上传JAR包到对应服务器
- ✅ 上传Docker Compose配置
- ✅ 上传部署脚本

#### 2. 在服务器1执行部署

```bash
ssh root@112.74.58.181
cd /opt/e-commerce/server1
./deploy.sh
```

等待MySQL和Nacos启动完成。

#### 3. 在服务器2执行部署

```bash
ssh root@154.219.104.242
cd /opt/e-commerce/server2
./deploy.sh
```

等待所有服务启动。

#### 4. 验证部署

访问Nacos控制台:
- http://112.74.58.181:8848/nacos
- http://154.219.104.242:8848/nacos
- 用户名/密码: nacos/123456

---

### 方式二: 手动部署

详细步骤请参考 `部署说明.md`

---

## 📋 架构设计

### 服务器分配

| 服务器 | IP | 配置 | 部署内容 |
|--------|-----|------|----------|
| 服务器1 | 112.74.58.181 | 2核2G | MySQL + Nacos节点1 + ec-user |
| 服务器2 | 154.219.104.242 | 2核8G | Nacos节点2+3 + Gateway + 6个业务服务 |

### Nacos集群

- 节点1: 112.74.58.181:8848
- 节点2: 154.219.104.242:8848
- 节点3: 154.219.104.242:8849

所有节点共享MySQL数据库(112.74.58.181:3306)

### 服务端口映射

**服务器1:**
- MySQL: 3306
- Nacos节点1: 8848 (HTTP), 9848 (gRPC)
- ec-user: 8082

**服务器2:**
- Nacos节点2: 8848 (HTTP), 9848 (gRPC)
- Nacos节点3: 8849 (HTTP), 9849 (gRPC)
- ec-gateway: 9090
- ec-content: 8083
- ec-product: 8084
- ec-order: 8085
- ec-payment: 8086
- ec-ai: 8087
- ec-notification: 8088

---

## ⚙️ 配置说明

### 应用配置更新

已为所有服务添加了多环境配置支持:

**开发环境(dev):**
- 默认激活
- 连接本地Nacos和MySQL

**生产环境(prod):**
- 通过环境变量 `SPRING_PROFILES_ACTIVE=prod` 激活
- 从环境变量读取Nacos和MySQL配置
- 支持动态配置覆盖

### 环境变量

部署时通过以下环境变量配置服务:

```yaml
SPRING_PROFILES_ACTIVE: prod
SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR: <Nacos地址列表>
SPRING_DATASOURCE_URL: jdbc:mysql://<MySQL地址>/e_commerce
SPRING_DATASOURCE_USERNAME: root
SPRING_DATASOURCE_PASSWORD: 123456
```

---

## 🔧 常用命令

### 查看服务状态
```bash
docker-compose ps
```

### 查看日志
```bash
docker-compose logs -f <service-name>
```

### 重启服务
```bash
docker-compose restart <service-name>
```

### 停止所有服务
```bash
docker-compose down
```

### 查看资源使用
```bash
docker stats
```

---

## ⚠️ 注意事项

### 1. 内存限制

服务器1只有2G内存,已设置严格的资源限制:
- MySQL: 512MB
- Nacos: 512MB
- ec-user: 512MB

如果服务启动失败,请检查内存使用。

### 2. 防火墙配置

确保开放必要端口,参考 `部署说明.md` 中的防火墙配置部分。

### 3. 跨服务器通信

所有服务通过公网IP通信,确保:
- 两台服务器网络互通
- 防火墙允许相应端口访问
- 延迟在可接受范围

### 4. 数据持久化

重要数据已挂载到宿主机:
- MySQL: `./mysql/data`
- Nacos: `./nacos*/data`

定期备份这些数据!

---

## 🐛 故障排查

### Nacos集群异常

1. 检查各节点日志
2. 确认节点间网络连通
3. 验证NACOS_SERVERS配置

### 服务注册失败

1. 确认Nacos集群正常
2. 检查服务配置的Nacos地址
3. 查看服务日志

### 数据库连接失败

1. 确认MySQL运行状态
2. 测试数据库连接
3. 检查防火墙规则

详细排查方法参考 `部署说明.md`

---

## 📞 技术支持

如遇问题,请按以下步骤排查:

1. 查看容器状态: `docker-compose ps`
2. 查看服务日志: `docker logs <container-name>`
3. 检查网络连接: `ping`, `telnet`
4. 查看资源使用: `free -h`, `docker stats`

---

## 🔄 版本更新

1. 本地重新打包: `mvn clean package`
2. 执行 `打包上传.sh` 上传新JAR包
3. 在服务器上重启对应服务
4. 验证服务正常启动

---

## 📝 后续优化建议

1. **添加Redis**: 考虑在服务器1添加Redis缓存
2. **负载均衡**: 可以使用Nginx做负载均衡
3. **监控告警**: 集成Prometheus + Grafana监控
4. **日志收集**: 使用ELK或Loki进行日志管理
5. **CI/CD**: 配置Jenkins或GitLab CI自动化部署
6. **备份策略**: 定期备份MySQL和Nacos数据

---

**祝部署顺利!** 🎉
