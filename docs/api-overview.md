# 接口说明

## 认证接口
- `POST /api/auth/register`：学员注册并直接开通可用状态
- `POST /api/auth/login`：账号密码登录
- `GET /api/auth/me`：获取当前用户信息

## 门户接口
- `GET /api/portal/home`：首页统计、推荐课程、公告

## 课程接口
- `GET /api/courses`：课程列表，支持 `keyword`、`type` 查询
- `GET /api/courses/{courseId}`：课程详情
- `POST /api/courses/{courseId}/enroll`：加入课程
- `PUT /api/courses/{courseId}/progress`：更新学习进度
- `POST /api/courses/{courseId}/notes`：新增课程笔记
- `POST /api/courses/{courseId}/comments`：新增课程评论

## 考试接口
- `GET /api/exams/overview`：获取当前用户待考/已通过考试列表
- `GET /api/exams/{examId}`：获取考试详情
- `POST /api/exams/{examId}/submit`：提交考试答案

## 个人中心接口
- `GET /api/profile/summary`：个人学习统计

## 管理端接口
- `GET /api/admin/users`：用户列表
- `GET /api/admin/users/{userId}`：用户详情，含学习课程、进度与成绩
- `POST /api/admin/users`：新增用户
- `PUT /api/admin/users/{userId}`：编辑用户基础信息、角色与状态
- `PATCH /api/admin/users/{userId}/review`：审核用户
- `PATCH /api/admin/users/{userId}/freeze`：冻结或解冻用户
- `GET /api/admin/teachers`：讲师列表
- `POST /api/admin/teachers`：新增讲师
- `PUT /api/admin/teachers/{teacherId}`：编辑讲师
- `GET /api/admin/courses/resources`：后台课程列表
- `POST /api/admin/courses/resources`：新增课程
- `PUT /api/admin/courses/resources/{courseId}`：编辑课程
- `GET /api/admin/questions`：题库列表
- `POST /api/admin/questions`：新增题目
- `PUT /api/admin/questions/{questionId}`：编辑题目
- `GET /api/admin/exams/manage`：考试组卷列表
- `POST /api/admin/exams/manage`：新增考试组卷
- `PUT /api/admin/exams/manage/{examId}`：编辑考试组卷
- `GET /api/admin/chapters`：章节列表，可按课程筛选
- `POST /api/admin/chapters`：新增课程章节并配置视频链接
- `PUT /api/admin/chapters/{chapterId}`：编辑课程章节和视频链接
- `GET /api/admin/materials`：课程资料列表，可按课程筛选
- `GET /api/admin/analytics`：统计分析总览，返回平台、课程、考试、机构和学员排行数据
- `POST /api/admin/materials/upload`：上传文件并直接挂接到课程章节
- `GET /api/admin/files/{fileId}/download`：下载已上传课程资料

## 鉴权说明
- 登录成功后通过 `Authorization: Bearer <token>` 传递 JWT
- 管理端接口要求 `ADMIN` 角色
- `demo` 环境下接口数据来自 H2 + JPA 持久化实体与启动初始化数据
