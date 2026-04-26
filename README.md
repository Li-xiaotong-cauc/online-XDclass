# 在线学堂课程电商平台 (Online XDClass)

## 你好世界！
**我是Edison，一个Java全栈初学者，这是我的第一个Java项目，此为后端部分，还原了一个简单的视频电商平台以及评论区互动的功能，我通过这个项目学习了Java后端的一些主流技术栈以及并发编程，过程中由Gemini和Claude帮助我完成了部分设计和落地，这个项目比较简陋，部分接口没有做很完善的高并发场景下的防御，但本人在代码中写了比较详细的注释，因此可能比较适合初学者拉取以供快速学习Java全栈和前后端分离的开发方式，此项目的数据库部分大家可以自行准备或者联系我**

## 项目简介

Online XDClass 是一个基于 Spring Boot 的在线视频课程电商和用户互动平台。该平台为用户提供完整的课程浏览、购买、学习和互动体验，包括视频管理、评论系统、订单管理、搜索功能等核心业务模块。

### 核心特性

- 🎥 **视频课程管理** - 完整的视频课程上传、展示和管理功能
- 👤 **用户认证体系** - 基于JWT的安全用户认证和授权机制
- 💬 **评论互动系统** - 支持用户对课程的评论、点赞等互动功能
- 🛒 **订单管理系统** - 完整的购物流程和订单管理
- 🔍 **全文搜索功能** - 基于Elasticsearch的高性能视频搜索
- ⚡ **多层缓存架构** - Redis + Caffeine 双层缓存设计
- 📧 **邮件通知系统** - 基于Spring Mail的邮件服务集成
- 🔐 **分布式锁机制** - Redisson分布式锁保证数据一致性
- 📢 **消息队列支持** - RabbitMQ异步消息处理

---

## 技术栈

### 后端框架
| 技术 | 版本 | 说明 |
|-----|------|------|
| **Spring Boot** | 2.7.18 | 核心框架 |
| **Java** | 1.8 | 编程语言 |
| **Maven** | Latest | 项目构建工具 |

### 数据存储
| 组件 | 用途 |
|-----|------|
| **MySQL** | 关系型数据库，存储业务数据 |
| **Redis** | 分布式缓存和会话存储 |
| **Elasticsearch** | 全文搜索引擎 |

### ORM框架
| 框架 | 说明 |
|-----|------|
| **MyBatis** | SQL映射框架 |

### 缓存方案
| 方案 | 用途 |
|-----|------|
| **Redis** | 分布式缓存、分布式锁、会话存储 |
| **Caffeine** | 本地内存缓存 |
| **Spring Cache** | 统一缓存抽象层 |

### 其他依赖
| 依赖 | 说明 |
|-----|------|
| **JWT (JJWT)** | 用户认证令牌 |
| **RabbitMQ** | 消息队列，异步任务处理 |
| **Redisson** | 分布式锁实现 |
| **Spring Mail** | 邮件服务 |
| **Guava** | Google工具库 |
| **Apache Commons Lang3** | 常用工具类 |

---

## 项目结构

```
online_xdclass/
├── src/
│   ├── main/
│   │   ├── java/net/xdclass/online_xdclass/
│   │   │   ├── OnlineXdclassApplication.java          # Spring Boot启动类
│   │   │   ├── annotations/                            # 自定义注解
│   │   │   │   ├── LoginOptional.java                 # 登录可选注解
│   │   │   │   └── MyCacheGuard.java                  # 缓存守卫注解
│   │   │   ├── aspect/                                 # AOP切面
│   │   │   │   └── CacheAspect.java                   # 缓存切面逻辑
│   │   │   ├── component/                              # Spring组件
│   │   │   │   └── BloomFilterPreheat.java            # 布隆过滤器预热组件
│   │   │   ├── config/                                 # 配置类
│   │   │   │   ├── BloomFilterConfig.java             # 布隆过滤器配置
│   │   │   │   ├── CacheKeyManager.java               # 缓存键管理
│   │   │   │   ├── CaffeineConfig.java                # Caffeine缓存配置
│   │   │   │   ├── InterceptorConfig.java             # 拦截器配置
│   │   │   │   ├── RedisTemplateConfig.java           # Redis配置
│   │   │   │   └── ThreadPoolConfig.java              # 线程池配置
│   │   │   ├── controller/                             # API控制层
│   │   │   │   ├── VideoController.java               # 视频API
│   │   │   │   ├── UserController.java                # 用户API
│   │   │   │   ├── CommentController.java             # 评论API
│   │   │   │   ├── VideoOrderController.java          # 订单API
│   │   │   │   ├── VideoSearchController.java         # 搜索API
│   │   │   │   └── RedisTest.java                     # Redis测试
│   │   │   ├── DO/                                     # 数据对象
│   │   │   │   └── CommentLikeDo.java
│   │   │   ├── enums/                                  # 枚举类
│   │   │   │   ├── BizCodeEnum.java                   # 业务码枚举
│   │   │   │   └── CommentSortEnum.java               # 评论排序枚举
│   │   │   ├── exception/                              # 异常处理
│   │   │   ├── interceptor/                            # HTTP拦截器
│   │   │   ├── message/                                # 消息相关
│   │   │   ├── model/                                  # 数据模型
│   │   │   │   ├── entity/                            # JPA实体
│   │   │   │   ├── es/                                # Elasticsearch模型
│   │   │   │   └── request/                           # API请求DTO
│   │   │   ├── repository/                             # 数据持久层
│   │   │   │   ├── mapper/                            # MyBatis Mapper接口
│   │   │   │   └── es/                                # Elasticsearch Repository
│   │   │   ├── service/                                # 业务逻辑层
│   │   │   │   ├── VideoService.java                  # 视频业务
│   │   │   │   ├── UserService.java                   # 用户业务
│   │   │   │   ├── CommentService.java                # 评论业务
│   │   │   │   ├── VideoOrderService.java             # 订单业务
│   │   │   │   ├── VideoSearchService.java            # 搜索业务
│   │   │   │   └── impl/                              # 服务实现类
│   │   │   ├── util/                                   # 工具类
│   │   │   └── vo/                                     # 视图对象
│   │   └── resources/
│   │       ├── application.yml                         # 应用配置
│   │       ├── mapper/                                 # MyBatis XML映射文件
│   │       │   ├── UserMapper.xml
│   │       │   ├── VideoMapper.xml
│   │       │   ├── CommentMapper.xml
│   │       │   ├── VideoOrderMapper.xml
│   │       │   └── EpisodeMapper.xml
│   │       ├── templates/                              # HTML模板
│   │       │   └── email-code.html                    # 邮件模板
│   │       └── static/                                 # 静态资源
│   └── test/                                           # 测试代码
├── pom.xml                                             # Maven依赖配置
├── mvnw & mvnw.cmd                                     # Maven Wrapper
└── README.md                                           # 本文件
```

---

## 主要模块功能说明

### 1. 视频管理模块 (VideoController & VideoService)
- **视频列表** - 获取所有课程视频列表
- **视频详情** - 获取单个视频的详细信息
- **轮播图** - 获取首页轮播图数据
- **缓存策略** - 集成Redis + Caffeine多层缓存

### 2. 用户认证模块 (UserController & UserService)
- **用户注册** - 支持邮箱/手机号注册，包含验证码验证
- **用户登录** - JWT Token认证
- **短信验证** - 集成验证码服务
- **邮件发送** - 邮件验证码通知

### 3. 评论互动模块 (CommentController & CommentService)
- **发布评论** - 用户对视频的评论功能
- **评论查询** - 支持多种排序方式（时间、点赞数等）
- **点赞功能** - 用户对评论的点赞操作
- **评论删除** - 用户管理自己的评论

### 4. 订单管理模块 (VideoOrderController & VideoOrderService)
- **订单创建** - 创建视频购买订单
- **订单查询** - 查询用户订单历史
- **订单支付** - 订单支付状态管理

### 5. 搜索功能模块 (VideoSearchController & VideoSearchService)
- **全文搜索** - 基于Elasticsearch的高性能搜索
- **搜索聚合** - 支持分类、标签等维度聚合
- **搜索排序** - 多字段排序支持

---

## 配置说明

### 关键配置文件：`application.yml`

#### 数据源配置
```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3307/online_xdclass
    username: [数据库用户名]
    password: [数据库密码]
```

#### Redis配置
```yaml
spring:
  redis:
    host: [Redis服务器地址]
    port: 6379
    password: [Redis密码]
    database: 0
    lettuce:
      pool:
        max-active: 20
        max-idle: 10
        min-idle: 0
```

#### Elasticsearch配置
```yaml
spring:
  elasticsearch:
    uris: http://[Elasticsearch服务器]:9200
```

#### RabbitMQ配置
```yaml
spring:
  rabbitmq:
    host: [RabbitMQ服务器地址]
    port: 5672
    username: [用户名]
    password: [密码]
    virtual-host: /test
```

#### 邮件配置
```yaml
spring:
  mail:
    host: smtp.qq.com
    port: 465
    username: [发件邮箱]
    password: [邮箱授权码]
    default-encoding: UTF-8
```

#### MyBatis配置
```yaml
mybatis:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: net.xdclass.online_xdclass.model
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

---

## 环境要求

### 必需环境
- **JDK** 1.8 或更高版本
- **Maven** 3.6.0 或更高版本

### 依赖服务
- **MySQL** 5.7+ 或 8.0+（存储业务数据）
- **Redis** 5.0+（缓存和会话）
- **Elasticsearch** 7.0+（全文搜索）
- **RabbitMQ** 3.8+（消息队列）
- **SMTP邮件服务**（如QQ邮箱、企业邮箱等）

---

## 安装与运行

### 第一步：克隆项目
```bash
git clone <项目仓库地址>
cd online_xdclass
```

### 第二步：配置依赖服务

#### MySQL 数据库
1. 创建数据库：
```sql
CREATE DATABASE online_xdclass CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. 导入数据库脚本（如果有 `.sql` 文件）：
```bash
mysql -u root -p online_xdclass < database-script.sql
```

#### Redis 服务
```bash
# 启动 Redis（Docker示例）
docker run -d -p 6379:6379 redis:latest

# 或使用本地Redis
redis-server
```

#### Elasticsearch 服务
```bash
# Docker启动
docker run -d -p 9200:9200 -e "discovery.type=single-node" docker.elastic.co/elasticsearch/elasticsearch:7.14.0
```

#### RabbitMQ 服务
```bash
# Docker启动
docker run -d -p 5672:5672 -p 15672:15672 rabbitmq:management
```

### 第三步：配置应用参数

编辑 `src/main/resources/application.yml`，填写以下参数：

- 数据库连接信息（地址、用户名、密码）
- Redis连接信息
- Elasticsearch服务地址
- RabbitMQ连接信息
- 邮件SMTP配置

### 第四步：构建项目
```bash
# 使用Maven构建
mvn clean package -DskipTests

# 或使用Maven Wrapper（推荐）
./mvnw clean package -DskipTests
```

### 第五步：运行应用

#### 方式一：使用Java命令
```bash
java -jar target/online_xdclass-0.0.1-SNAPSHOT.jar
```

#### 方式二：使用Maven插件
```bash
./mvnw spring-boot:run
```

#### 方式三：在IDE中运行
直接在IDE中运行 `OnlineXdclassApplication.java` 的 `main` 方法。

### 应用启动成功
应用将默认在 `http://localhost:8080` 启动

---

## API 接口示例

### 1. 获取视频列表
```
GET /api/v1/pub/video/list
```

### 2. 获取视频详情
```
GET /api/v1/pub/video/find_detail_by_id?video_id=1
```

### 3. 获取首页轮播
```
GET /api/v1/pub/video/list_banner
```

### 4. 用户注册
```
POST /api/v1/pri/user/register
Content-Type: application/json

{
  "userInfo": {
    "phone": "13800138000",
    "password": "password123"
  },
  "phoneCode": "123456"
}
```

### 5. 用户登录
```
POST /api/v1/pri/user/login
Content-Type: application/json

{
  "phone": "13800138000",
  "password": "password123"
}
```

### 6. 发送验证码
```
POST /api/v1/pri/user/send_sms
Content-Type: application/json

{
  "phone": "13800138000",
  "imgCode": "abcd",
  "imgCodeKey": "key123"
}
```

---

## 核心设计亮点

### 1. 多层缓存架构
- **本地缓存** (Caffeine) - 热数据本地缓存，减少网络IO
- **分布式缓存** (Redis) - 跨服务器缓存共享
- **缓存预热** - 应用启动时预加载热数据
- **缓存失效** - AOP切面统一管理缓存

### 2. 安全认证机制
- **JWT Token** - 无状态的分布式认证
- **拦截器** - 请求级别的权限验证
- **自定义注解** - `@LoginOptional` 灵活控制登录需求

### 3. 分布式设计
- **Redisson分布式锁** - 高并发环保下的数据一致性
- **消息队列** (RabbitMQ) - 异步处理耗时业务
- **Elasticsearch** - 分布式全文搜索

### 4. 异常处理
- **统一异常体系** - 自定义异常类 `XDException`
- **全局异常处理** - 统一的API响应格式

### 5. 数据库优化
- **MyBatis ORM** - 灵活的SQL映射
- **驼峰命名映射** - 自动转换数据库下划线到Java驼峰
- **SQL日志** - 开发环境打印执行SQL便于调试

---

## 常见问题

### Q1: 如何重置数据库？
可以清空数据库后重新运行初始化脚本：
```sql
DROP DATABASE IF EXISTS online_xdclass;
CREATE DATABASE online_xdclass CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- 然后导入初始化脚本
```

### Q2: Redis连接失败怎么办？
检查以下几点：
- Redis服务是否正常运行
- 连接地址和端口是否正确
- 防火墙是否允许连接
- 密码是否正确

### Q3: Elasticsearch搜索不到数据？
- 确认Elasticsearch服务运行正常
- 确保索引已创建并有数据
- 检查分词器配置是否正确

### Q4: 邮件发送失败？
- 验证SMTP服务器地址是否正确
- 确认邮箱授权码是否有效
- 检查是否开启SSL加密
- 查看应用日志获取详细错误信息

### Q5: 消息队列连接失败？
- 确保RabbitMQ服务运行
- 验证用户名和密码
- 检查virtual-host是否存在

---

## 开发指南

### 代码规范
- 使用驼峰命名法
- Service接口 + Impl实现类的设计模式
- 数据库表名使用下划线，类属性使用驼峰
- 所有API返回统一的JsonData格式

### 日志规范
- 重要操作记录到日志
- 使用不同的日志级别（DEBUG, INFO, WARN, ERROR）
- 不记录敏感信息（密码、密钥等）

### 提交规范
- 清晰的commit信息
- 避免提交敏感配置文件（使用 `.gitignore`）
- 定期合并到主分支

---

## 性能优化建议

1. **缓存优化**
   - 合理设置缓存过期时间
   - 使用布隆过滤器避免缓存穿透
   - 监控缓存命中率

2. **数据库优化**
   - 为热点字段添加索引
   - 避免大表全表扫描
   - 定期分析和优化慢查询

3. **搜索优化**
   - 定期优化Elasticsearch索引
   - 调整分片和副本数量
   - 监控搜索性能

4. **并发优化**
   - 合理配置线程池
   - 使用分布式锁控制并发
   - 实现限流机制

---

## 安全建议

⚠️ **重要安全提示**

1. **不要在代码中硬编码密钥和密码**
   - 使用环境变量或配置中心管理敏感信息
   - 生产环境使用专业的密钥管理服务

2. **定期更新依赖**
   ```bash
   ./mvnw dependency:update-check
   ```

3. **启用HTTPS**
   - 生产环境必须使用HTTPS
   - 配置安全的SSL证书

4. **输入验证**
   - 对所有用户输入进行验证
   - 防止SQL注入、XSS等攻击

5. **访问控制**
   - 实施最小权限原则
   - 定期审计用户权限

6. **日志和监控**
   - 记录重要的安全事件
   - 设置告警规则

---

## 部署指南

### Docker 部署（推荐）

创建 `Dockerfile`：
```dockerfile
FROM openjdk:8-jdk-slim
COPY target/online_xdclass-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

构建和运行：
```bash
docker build -t online-xdclass:latest .
docker run -d -p 8080:8080 online-xdclass:latest
```

### Docker Compose 部署

创建 `docker-compose.yml` 来管理所有依赖服务。

### Kubernetes 部署

使用 Kubernetes YAML配置进行容器编排。

---

## 监控和日志

### 应用日志
- 日志文件位置：`logs/` 目录
- 日志级别配置在 `application.yml`
- 使用专业日志收集系统（如ELK）

### 性能监控
- 监控应用CPU、内存使用率
- 监控数据库连接池状态
- 监控缓存命中率和响应时间

### 错误追踪
- 集成错误追踪系统（如Sentry）
- 定期分析错误日志

---

## 许可证

本项目采用 [MIT License](LICENSE)

---

## 贡献指南

欢迎提交 Pull Request 或报告问题！

1. Fork 项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 打开 Pull Request

---

## 联系方式

如有问题或建议，欢迎通过以下方式联系：
- 提交 GitHub Issue
- 发送邮件至 codeonstring1024@gmail.com

---

## 相关资源

- [Spring Boot 官方文档](https://spring.io/projects/spring-boot)
- [MyBatis 文档](https://mybatis.org/)
- [Elasticsearch 官方文档](https://www.elastic.co/guide/en/elasticsearch/reference/current/index.html)
- [RabbitMQ 官方文档](https://www.rabbitmq.com/documentation.html)
- [Redis 官方文档](https://redis.io/documentation)

---

**README主要使用Claude编写**

**最后更新时间**: 2026年4月26日

**项目版本**: 0.0.1-SNAPSHOT
