#!/bin/bash
# ============================================
# 服务器2快速部署脚本 (154.219.104.242)
# 在服务器2上执行此脚本
# ============================================

set -e

echo "========================================="
echo "服务器2部署脚本 - e-commerce项目"
echo "========================================="

# 颜色定义
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 检查是否以root权限运行
if [ "$EUID" -ne 0 ]; then 
    echo -e "${RED}请以root权限运行此脚本${NC}"
    exit 1
fi

# 创建部署目录
DEPLOY_DIR="/opt/e-commerce/server2"
mkdir -p $DEPLOY_DIR
cd $DEPLOY_DIR

echo -e "${YELLOW}[1/6] 检查Docker安装...${NC}"
if ! command -v docker &> /dev/null; then
    echo -e "${RED}Docker未安装，正在安装Docker...${NC}"
    curl -fsSL https://get.docker.com | sh
    systemctl start docker
    systemctl enable docker
else
    echo -e "${GREEN}Docker已安装${NC}"
fi

if ! command -v docker-compose &> /dev/null; then
    echo -e "${RED}Docker Compose未安装，正在安装...${NC}"
    curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
else
    echo -e "${GREEN}Docker Compose已安装${NC}"
fi

echo -e "${YELLOW}[2/6] 创建必要目录...${NC}"
mkdir -p nacos2/logs
mkdir -p nacos2/data
mkdir -p nacos3/logs
mkdir -p nacos3/data

echo -e "${YELLOW}[3/6] 请确认docker-compose.yaml文件已在当前目录${NC}"
if [ ! -f "docker-compose.yaml" ]; then
    echo -e "${RED}错误: docker-compose.yaml文件不存在!${NC}"
    echo -e "${RED}请先上传docker-compose-server2.yaml并重命名为docker-compose.yaml${NC}"
    exit 1
fi

echo -e "${YELLOW}[4/6] 请确认所有JAR包已在当前目录${NC}"
REQUIRED_JARS=("ec-gateway.jar" "ec-content.jar" "ec-product.jar" "ec-order.jar" "ec-payment.jar" "ec-ai.jar" "ec-notification.jar")
MISSING_JARS=()

for jar in "${REQUIRED_JARS[@]}"; do
    if [ ! -f "$jar" ]; then
        MISSING_JARS+=("$jar")
    fi
done

if [ ${#MISSING_JARS[@]} -gt 0 ]; then
    echo -e "${RED}警告: 以下JAR包不存在:${NC}"
    for jar in "${MISSING_JARS[@]}"; do
        echo -e "${RED}  - $jar${NC}"
    done
    echo -e "${YELLOW}请将打包好的JAR包放到当前目录${NC}"
    read -p "是否继续启动Nacos集群? (y/n): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

echo -e "${YELLOW}[5/6] 配置防火墙规则...${NC}"
if command -v firewall-cmd &> /dev/null; then
    firewall-cmd --permanent --add-port=8848/tcp
    firewall-cmd --permanent --add-port=9848/tcp
    firewall-cmd --permanent --add-port=8849/tcp
    firewall-cmd --permanent --add-port=9849/tcp
    firewall-cmd --permanent --add-port=9090/tcp
    firewall-cmd --permanent --add-port=8083-8088/tcp
    firewall-cmd --reload
    echo -e "${GREEN}防火墙规则已配置${NC}"
else
    echo -e "${YELLOW}firewalld未安装，跳过防火墙配置${NC}"
fi

echo -e "${YELLOW}[6/6] 启动服务...${NC}"
echo -e "${GREEN}启动顺序: Nacos节点2,3 -> 业务服务${NC}"

# 先启动Nacos集群
echo -e "${YELLOW}正在启动Nacos节点2和3...${NC}"
docker-compose up -d nacos2 nacos3
echo -e "${YELLOW}等待Nacos集群启动(90秒)...${NC}"
sleep 90

# 检查Nacos状态
if docker ps | grep -q nacos2 && docker ps | grep -q nacos3; then
    echo -e "${GREEN}Nacos节点2和3启动成功${NC}"
else
    echo -e "${RED}Nacos节点启动失败!${NC}"
    exit 1
fi

# 验证Nacos集群连接
echo -e "${YELLOW}测试与服务器1的Nacos节点1连通性...${NC}"
if ping -c 2 112.74.58.181 > /dev/null 2>&1; then
    echo -e "${GREEN}可以连接到服务器1${NC}"
else
    echo -e "${RED}警告: 无法ping通服务器1(112.74.58.181)${NC}"
    echo -e "${YELLOW}请检查网络连接和防火墙设置${NC}"
fi

# 启动所有业务服务
echo -e "${YELLOW}正在启动所有业务服务...${NC}"
docker-compose up -d

echo -e "${YELLOW}等待服务启动(60秒)...${NC}"
sleep 60

echo ""
echo -e "${GREEN}=========================================${NC}"
echo -e "${GREEN}服务器2部署完成!${NC}"
echo -e "${GREEN}=========================================${NC}"
echo ""
echo "查看服务状态: docker-compose ps"
echo "查看所有容器日志: docker-compose logs -f"
echo ""
echo "服务端口:"
echo "- Nacos控制台: http://154.219.104.242:8848/nacos"
echo "- API网关: http://154.219.104.242:9090"
echo "- ec-content: 8083"
echo "- ec-product: 8084"
echo "- ec-order: 8085"
echo "- ec-payment: 8086"
echo "- ec-ai: 8087"
echo "- ec-notification: 8088"
echo ""
echo "下一步:"
echo "1. 访问Nacos控制台验证所有服务已注册"
echo "2. 测试API网关访问"
echo "3. 检查各服务日志确认无异常"
echo ""
