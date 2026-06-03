-- 智慧养生平台 · 多 schema 初始化
-- 挂载路径：docker-compose volumes -> ./resources/mysql-init:/docker-entrypoint-initdb.d
-- MySQL 首次启动时自动执行
-- 注意首次启动是没有数据库的，需要手动创建，docker exec -it mysql mysql -uroot -p123456 -e "CREATE DATABASE IF NOT EXISTS ec_expert DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

CREATE DATABASE IF NOT EXISTS ec_auth       DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_user       DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_content    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_community    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_product    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_order      DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_payment    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_ai         DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_notify     DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_consultation  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ec_expert       DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
