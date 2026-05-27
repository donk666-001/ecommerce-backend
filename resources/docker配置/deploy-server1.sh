#!/bin/bash
# ============================================
# 服务器1快速部署脚本 (112.74.58.181)
# 在服务器1上执行此脚本
# ============================================

set -e

echo "========================================="
echo "服务器1部署脚本 - e-commerce项目"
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
DEPLOY_DIR="/opt/e-commerce/server1"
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
mkdir -p mysql/data
mkdir -p mysql/conf
mkdir -p mysql-init
mkdir -p nacos1/logs
mkdir -p nacos1/data

echo -e "${YELLOW}[3/6] 请确认docker-compose.yaml文件已在当前目录${NC}"
if [ ! -f "docker-compose.yaml" ]; then
    echo -e "${RED}错误: docker-compose.yaml文件不存在!${NC}"
    echo -e "${RED}请先上传docker-compose-server1.yaml并重命名为docker-compose.yaml${NC}"
    exit 1
fi

echo -e "${YELLOW}[4/6] 请确认JAR包已在当前目录${NC}"
if [ ! -f "ec-user.jar" ]; then
    echo -e "${RED}警告: ec-user.jar文件不存在!${NC}"
    echo -e "${YELLOW}请将打包好的JAR包重命名为ec-user.jar并放到当前目录${NC}"
    read -p "是否继续启动基础服务? (y/n): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

echo -e "${YELLOW}[5/6] 配置防火墙规则...${NC}"
if command -v firewall-cmd &> /dev/null; then
    firewall-cmd --permanent --add-port=3306/tcp
    firewall-cmd --permanent --add-port=8848/tcp
    firewall-cmd --permanent --add-port=9848/tcp
    firewall-cmd --permanent --add-port=8082/tcp
    firewall-cmd --reload
    echo -e "${GREEN}防火墙规则已配置${NC}"
else
    echo -e "${YELLOW}firewalld未安装，跳过防火墙配置${NC}"
fi

echo -e "${YELLOW}[6/6] 启动服务...${NC}"
echo -e "${GREEN}启动顺序: MySQL -> Nacos -> ec-user${NC}"

# 启动MySQL
echo -e "${YELLOW}正在启动MySQL...${NC}"
docker-compose up -d mysql
echo -e "${YELLOW}等待MySQL启动(30秒)...${NC}"
sleep 30

# 检查MySQL状态
if docker ps | grep -q mysql; then
    echo -e "${GREEN}MySQL启动成功${NC}"
else
    echo -e "${RED}MySQL启动失败!${NC}"
    exit 1
fi

# 初始化Nacos数据库（如果需要）
if [ -f "nacos-cluster-init.sql" ]; then
    echo -e "${YELLOW}正在初始化Nacos数据库...${NC}"
    docker exec -i mysql mysql -uroot -p123456 e_commerce < nacos-cluster-init.sql || true
fi

# 启动Nacos节点1
echo -e "${YELLOW}正在启动Nacos节点1...${NC}"
docker-compose up -d nacos1
echo -e "${YELLOW}等待Nacos启动(60秒)...${NC}"
sleep 60

# 检查Nacos状态
if docker ps | grep -q nacos1; then
    echo -e "${GREEN}Nacos节点1启动成功${NC}"
else
    echo -e "${RED}Nacos节点1启动失败!${NC}"
    exit 1
fi

# 启动ec-user服务（如果JAR包存在）
if [ -f "ec-user.jar" ]; then
    echo -e "${YELLOW}正在启动ec-user服务...${NC}"
    docker-compose up -d ec-user
    echo -e "${YELLOW}等待ec-user启动(30秒)...${NC}"
    sleep 30
    
    if docker ps | grep -q ec-user; then
        echo -e "${GREEN}ec-user启动成功${NC}"
    else
        echo -e "${RED}ec-user启动失败!${NC}"
    fi
fi

echo ""
echo -e "${GREEN}=========================================${NC}"
echo -e "${GREEN}服务器1部署完成!${NC}"
echo -e "${GREEN}=========================================${NC}"
echo ""
echo "查看服务状态: docker-compose ps"
echo "查看日志: docker-compose logs -f"
echo ""
echo "下一步:"
echo "1. 在服务器2上执行部署脚本"
echo "2. 访问Nacos控制台: http://112.74.58.181:8848/nacos"
echo "3. 验证集群状态"
echo ""
