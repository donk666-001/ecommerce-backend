#!/bin/bash
# ============================================
# 本地打包和上传脚本
# 在本地开发机器上执行
# ============================================

set -e

echo "========================================="
echo "e-commerce项目打包和上传脚本"
echo "========================================="

# 颜色定义
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 配置
SERVER1_IP="112.74.58.181"
SERVER2_IP="154.219.104.242"
PROJECT_ROOT="/Users/shadowabyss/Desktop/softWare/code/02 java/e-commerce"

echo -e "${YELLOW}[1/4] 开始打包所有服务...${NC}"

cd "$PROJECT_ROOT/ec-services"

# 打包所有服务
echo -e "${YELLOW}执行Maven打包...${NC}"
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo -e "${RED}打包失败!${NC}"
    exit 1
fi

echo -e "${GREEN}打包成功!${NC}"

# 打包网关服务
cd "$PROJECT_ROOT/ec-gateway"
echo -e "${YELLOW}打包网关服务...${NC}"
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo -e "${RED}网关打包失败!${NC}"
    exit 1
fi

echo ""
echo -e "${YELLOW}[2/4] 上传文件到服务器1 (${SERVER1_IP})...${NC}"

# 上传docker-compose配置
echo -e "${YELLOW}上传docker-compose-server1.yaml...${NC}"
scp "$PROJECT_ROOT/resources/docker配置/docker-compose-server1.yaml" root@${SERVER1_IP}:/opt/e-commerce/server1/docker-compose.yaml

# 上传Nacos初始化SQL
echo -e "${YELLOW}上传nacos-cluster-init.sql...${NC}"
scp "$PROJECT_ROOT/resources/docker配置/nacos-cluster-init.sql" root@${SERVER1_IP}:/opt/e-commerce/server1/

# 上传ec-user JAR
echo -e "${YELLOW}上传ec-user.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-user/target/ec-user-0.0.1-SNAPSHOT.jar" root@${SERVER1_IP}:/opt/e-commerce/server1/ec-user.jar

# 上传部署脚本
echo -e "${YELLOW}上传deploy-server1.sh...${NC}"
scp "$PROJECT_ROOT/resources/docker配置/deploy-server1.sh" root@${SERVER1_IP}:/opt/e-commerce/server1/deploy.sh
ssh root@${SERVER1_IP} "chmod +x /opt/e-commerce/server1/deploy.sh"

echo ""
echo -e "${YELLOW}[3/4] 上传文件到服务器2 (${SERVER2_IP})...${NC}"

# 上传docker-compose配置
echo -e "${YELLOW}上传docker-compose-server2.yaml...${NC}"
scp "$PROJECT_ROOT/resources/docker配置/docker-compose-server2.yaml" root@${SERVER2_IP}:/opt/e-commerce/server2/docker-compose.yaml

# 上传所有业务服务JAR包
echo -e "${YELLOW}上传ec-gateway.jar...${NC}"
scp "$PROJECT_ROOT/ec-gateway/target/ec-gateway-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-gateway.jar

echo -e "${YELLOW}上传ec-content.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-content/target/ec-content-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-content.jar

echo -e "${YELLOW}上传ec-product.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-product/target/ec-product-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-product.jar

echo -e "${YELLOW}上传ec-order.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-order/target/ec-order-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-order.jar

echo -e "${YELLOW}上传ec-payment.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-payment/target/ec-payment-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-payment.jar

echo -e "${YELLOW}上传ec-ai.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-ai/target/ec-ai-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-ai.jar

echo -e "${YELLOW}上传ec-notification.jar...${NC}"
scp "$PROJECT_ROOT/ec-services/ec-notification/target/ec-notification-0.0.1-SNAPSHOT.jar" root@${SERVER2_IP}:/opt/e-commerce/server2/ec-notification.jar

# 上传部署脚本
echo -e "${YELLOW}上传deploy-server2.sh...${NC}"
scp "$PROJECT_ROOT/resources/docker配置/deploy-server2.sh" root@${SERVER2_IP}:/opt/e-commerce/server2/deploy.sh
ssh root@${SERVER2_IP} "chmod +x /opt/e-commerce/server2/deploy.sh"

echo ""
echo -e "${YELLOW}[4/4] 上传部署说明文档...${NC}"
scp "$PROJECT_ROOT/resources/docker配置/部署说明.md" root@${SERVER1_IP}:/opt/e-commerce/server1/
scp "$PROJECT_ROOT/resources/docker配置/部署说明.md" root@${SERVER2_IP}:/opt/e-commerce/server2/

echo ""
echo -e "${GREEN}=========================================${NC}"
echo -e "${GREEN}所有文件上传完成!${NC}"
echo -e "${GREEN}=========================================${NC}"
echo ""
echo "下一步操作:"
echo ""
echo "1. 登录服务器1并执行部署脚本:"
echo -e "${YELLOW}   ssh root@${SERVER1_IP}${NC}"
echo -e "${YELLOW}   cd /opt/e-commerce/server1${NC}"
echo -e "${YELLOW}   ./deploy.sh${NC}"
echo ""
echo "2. 等待服务器1部署完成后，登录服务器2并执行部署脚本:"
echo -e "${YELLOW}   ssh root@${SERVER2_IP}${NC}"
echo -e "${YELLOW}   cd /opt/e-commerce/server2${NC}"
echo -e "${YELLOW}   ./deploy.sh${NC}"
echo ""
echo "3. 部署完成后访问:"
echo "   - Nacos控制台: http://${SERVER1_IP}:8848/nacos 或 http://${SERVER2_IP}:8848/nacos"
echo "   - API网关: http://${SERVER2_IP}:9090"
echo ""
