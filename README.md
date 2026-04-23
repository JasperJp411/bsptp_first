# BSPTP 项目说明

## 项目概述
- 项目名称：基层卫生人员网络培训平台
- 前端技术：Vue3 + Vite + TypeScript + Element Plus
- 后端技术：Spring Boot 3 + Spring Security + JWT
- 默认数据库目标：MySQL 8
- 当前演示模式：`demo` 配置使用 H2 内存数据库 + JPA 持久化实体 + 启动初始化数据，便于本地快速运行
- 数据库迁移方式：后端已接入 Flyway，基线脚本位于 `server/src/main/resources/db/migration`

## 目录结构
- `web`：前端工程
- `server`：后端工程
- `doc`：原始需求与设计文档
- `docs`：开发同步文档、开发日志、接口说明

## 已实现范围
- 用户注册与账号密码登录
- JWT 鉴权与基础权限控制
- 首页概览、课程列表、课程详情
- 课程加入、进度更新、笔记与评论
- 课程考试查看与提交
- 个人中心学习档案展示
- 管理端用户列表、审核、冻结、用户新增
- 核心主流程已切换为数据库读写，演示数据由 `demo` 启动器自动初始化
- 用户姓名已正式落库，不再由账号字段临时充当展示名

## 演示账号
- 管理员：`admin / Admin@123`
- 学员：`zhangsan / User@123`

## 本地运行
### 后端（正式 MySQL）
```bash
cd server
mvn spring-boot:run "-Dspring-boot.run.arguments=--spring.datasource.password=123456"
```

- 默认连接 `localhost:3306/bsptp`
- 默认账号：`root`
- 当前仓库已内置 Flyway 基线脚本，首次启动会自动建表
- 空库首次启动会自动补入演示账号和基础课程，便于联调与验收

### 后端（demo/H2）
```bash
cd server
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

### 前端
```bash
cd web
npm install
npm run dev
```

- 前端开发代理默认转发到 `http://localhost:8080`
- 如需切换目标后端，可设置环境变量 `VITE_API_TARGET`

## 后续建议
- 继续扩展资源管理、题库管理和考试后台配置
- 补充资源管理、统计分析、离线学习、短信验证码与实名认证接入
- 将 `App.vue` 拆分为路由页面、组件和 Pinia 状态模块
