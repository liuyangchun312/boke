# 个人博客项目面试复习指南

依据 2026-10-04 当前工作区源码整理。本文说明实际实现，不代表重新运行测试或进行线上验收。第一人称回答只应用于你实际参与、能够解释的工作；个人贡献、开发周期、流量和性能数字需要依据真实经历补充。

## 1. 先准确定位项目

这是一个围绕江西泰和风物、人文与日常的个人博客，同时具备公开阅读端和管理员内容管理端。重点是完成“写文章、保存草稿、发布、阅读、互动、审核”的完整流程。

项目有两个可替换的后端实现，共用 Vue 前端和基本一致的 API 契约：

| 方案 | 前端 | 后端 | 数据库 | 定位 |
| --- | --- | --- | --- | --- |
| Java 本地 | Vue 3 + Vite | Java 17 + Spring Boot 3.3.5 | H2 文件库 | 本地开发，重启保留数据 |
| Java 自建部署 | 相同前端 | Spring Boot + Spring Security + Spring JDBC | MySQL + Flyway | 已接入配置和驱动的部署方案 |
| 当前线上 | Cloudflare Pages 托管前端 | Pages Functions / Workers，JavaScript | D1，基于 SQLite | 当前线上使用的方案 |

不能说线上请求先经过 Workers 再调用 Java：当前 Cloudflare API 直接访问 D1。H2、MySQL、D1 之间也没有自动数据同步。

## 2. 90 秒介绍稿

> 这个项目是一个前后端分离的个人博客，面向读者提供文章阅读、搜索、分类标签筛选、时间归档、点赞和留言，面向管理员提供登录、Markdown 编辑、草稿保存、发布下架以及留言审核和回复。
>
> 前端使用 Vue 3、Vue Router 和 Vite。Java 后端使用 Java 17、Spring Boot 3、Spring Security、JWT 和 Spring JDBC，本地用 H2 文件数据库，也接入了 MySQL 和 Flyway 迁移。为了降低个人站点的服务器维护成本，项目还实现了兼容同一套前端接口的 Cloudflare 后端，当前线上运行在 Pages、Functions 和 D1 上。
>
> 我会重点介绍三个实现：第一，公开接口与后台接口分离，由后端保证草稿和未审核评论不会公开；第二，点赞使用文章与访客的联合主键，并通过 PUT 设置目标状态，保证同一访客重复请求不重复计数；第三，前端使用取消请求和请求版本判断，防止快速切换文章或登录状态后，旧响应覆盖新状态。
>
> 项目已经编写发布流程、认证、互动和数据库重启持久化方面的测试。当前规模定位是个人博客，后续主要优化方向是服务端查询分页、列表减小返回体、评论分页和反垃圾能力。

最后一段的“编写测试”是在介绍仓库内容。只有你亲自运行并确认结果后，才说“这些测试通过了”。不要将自动化生成或他人完成的内容全部表述为个人独立完成。

## 3. 架构怎么讲

Java 请求链路：

```text
Vue 页面 -> services/api.js -> /api
        -> Spring Security / JWT 过滤器
        -> Controller -> Service -> Repository -> JdbcTemplate -> 数据库
```

Cloudflare 请求链路：

```text
浏览器 -> Cloudflare Pages 静态页面
       -> /api/* -> Pages Function -> handleApi -> D1
```

Java 按业务划分 post、auth、comment、like、taxonomy 模块。Controller 接收 HTTP 参数和请求体，Service 处理业务规则，Repository 封装持久化。这样权限、发布规则、SQL 和页面不会混在同一个地方。

前端把页面、组件、接口访问和工具函数分开。`usePublicPosts` 复用公开文章加载逻辑；`api.js` 统一请求、认证头、超时和错误；`blog.js` 负责排序、筛选、归档和编辑数据转换。

本项目使用 Spring JDBC / JdbcTemplate，不是 MyBatis 或 JPA。没有微服务、消息队列、分布式锁或已接入的 Redis 缓存。

## 4. 一篇文章发布后，读者怎么读到

1. 管理员登录获得 JWT，后台请求在 Authorization 中携带 Bearer token。
2. 编辑器提交标题、正文、分类、标签、slug 和状态，正文保留原始 Markdown。
3. 后端校验必填字段，处理摘要、标签去重和 slug 冲突；未传状态默认 DRAFT。
4. Java 仓储在事务内保存文章并替换标签，避免文章更新成功而标签更新失败。
5. 发布将状态设为 PUBLISHED，并维护发布时间；下架恢复 DRAFT、清除发布时间。
6. 公开文章列表只返回 PUBLISHED；直接访问草稿详情也返回 404。
7. 前端把 Markdown 转成 HTML，再清洗后展示，生成目录、阅读进度和上下篇。

公开分类、标签同样只从已发布文章生成。评论和点赞接口也检查文章是否已发布，不能靠知道文章 ID 绕过限制。管理员是否登录不会改变公开接口的可见范围。

源码入口：`backend/src/main/java/com/example/blog/post/service/PostService.java`、`post/repository/JdbcPostRepository.java`、`cloudflare/src/api.js`。

## 5. 认证与授权

认证回答“你是谁”，授权回答“你能做什么”。登录成功不等于能访问所有接口，后台还需要 ADMIN 角色。

### Java 版本

登录校验数据库账户的 BCrypt 密码哈希，成功后签发带 subject、role、issuedAt 和 expiration 的签名 JWT。过滤器校验 token 后，还会查询用户是否存在、是否启用，并用数据库当前角色构造 Spring Security 身份。后台 `/api/admin/**` 要求 ADMIN。

Spring Security 使用 STATELESS，不创建用于认证的服务器 Session。但“无状态”不代表“完全不查数据库”：这个实现为了读取账户当前状态，每次有效 token 认证仍会查用户表。

前端把 token 存在 localStorage；公开接口默认不携带管理员 token。退出登录清除浏览器 token，Java 没有 token 黑名单和 refresh token。复制出去的旧 token 不会因为点击退出就自动失效；修改 Java 管理员密码也没有直接让所有旧 token 失效的机制。

### Cloudflare 版本

使用 Web Crypto 的 PBKDF2-SHA256，随机盐、100000 次迭代保存密码哈希；用 jose 签发和校验 HS256 JWT，验证 issuer、audience 和过期时间，有效期一小时。管理员通过运行时 Secrets 配置，没有 Java 那样的 users 表。

签名密钥由 JWT secret 和管理员密码哈希共同派生，因此旋转任一项后，旧 token 的签名验证都会失败。不要把这个行为套用到 Java 版本。

### 高频追问

**JWT 是加密吗？** 普通签名 JWT 的 payload 可解码，签名用于检测篡改，不应放密码等敏感内容。

**为什么关闭 CSRF？** 当前后台使用显式添加的 Bearer header，不依赖浏览器自动携带的认证 Cookie，经典 Cookie 会话的 CSRF 条件不同。Cloudflare 还拒绝带有异源 Origin 的写请求。若以后改 Cookie 认证，需要重新设计 CSRF 保护。

**localStorage 安全吗？** 优点是实现简单，但同源 XSS 能读取 token。当前通过 Markdown 禁止原始 HTML、DOMPurify 和文本渲染降低风险，不能说完全杜绝 XSS。后续可评估 HttpOnly、Secure、SameSite Cookie，同时处理 CSRF。

源码入口：`config/SecurityConfig.java`、`auth/security/JwtAuthenticationFilter.java`、`auth/security/JwtService.java`、`cloudflare/src/auth.js`。

## 6. 点赞为什么不会重复计数

浏览器生成随机访客标识并保存，点赞请求通过 `X-Visitor-Id` 发送。点赞表用 `(post_id, visitor_id)` 作联合主键；D1 对应 `(postId, visitorId)`。

接口为 `PUT /api/posts/{id}/likes`，请求明确表达 `{ "liked": true }` 或 `{ "liked": false }`。true 创建记录，false 删除记录；同一个 true 请求重试，不会变成取消点赞。

Java 插入碰到重复键时视为已点赞；D1 使用 `ON CONFLICT ... DO NOTHING`。唯一约束由数据库兜底，即使两个请求同时进来，也不能插入两条相同记录。Java 的修改和状态读取使用 READ_COMMITTED 事务；D1 将修改和状态查询放入 batch。

**为什么不能先查后插？** 两个并发请求可能同时查到不存在，然后同时插入。先查可以优化体验，最终一致性仍要依赖唯一约束和冲突处理。

**为什么不提供 toggle 接口？** 网络重试可能把状态反复翻转。设置目标状态更容易保持幂等。幂等指重复操作的最终效果一致，不保证响应里的全站点赞数永远不变，其他访客仍可能点赞。

**能保证一个人只点赞一次吗？** 只能保证同一访客标识对同一文章不重复。清除浏览器数据、换设备或伪造新标识仍可再点赞。这不是强身份认证或完整反刷系统。

点赞数由点赞记录 COUNT 得到，没有单独维护一个容易失步的累加计数。删除文章通过外键级联删除点赞，后台也可主动清空点赞。

源码入口：`like/service/LikeService.java`、`like/repository/JdbcLikeRepository.java`、`db/migration/V2__add_likes_and_comment_moderation.sql`。

## 7. 评论审核和回复

新留言设为 PENDING，管理员可以改为 APPROVED 或 HIDDEN。公开接口只返回 APPROVED，公开评论数也只统计 APPROVED。回复放在评论的 reply 和 repliedAt 字段，随该评论的可见状态一起公开；空回复会清除回复内容和时间。

这里是单层读者留言和作者回复，没有多级楼中楼。访客不需要注册，不存在面向读者的用户注册系统。删除文章时级联删除评论，避免留下没有所属文章的互动数据。

迁移 V2 给旧评论默认 APPROVED，是为了保留升级前已有留言的公开状态；业务创建新评论时显式设为 PENDING。这两个默认行为有不同目的。

线上 Cloudflare 每 IP 每分钟最多 5 次登录、3 次评论尝试，使用 D1 固定时间窗保存计数。Java 自建部署示例在 Nginx 配置限流，算法和突发配置与 Cloudflare 不完全相同，不能说 Java 应用本身实现了相同限流。

固定窗口在跨分钟边界时可能短时间集中放行，属于基础保护。匿名标识、限流和审核不能替代完整反垃圾系统，后续可加 Turnstile 和行为检测。

## 8. 数据库怎么设计

Java 主要有五张业务表：

| 表 | 核心内容 | 关键约束 |
| --- | --- | --- |
| posts | 标题、slug、Markdown、分类、状态、时间、阅读量 | id 主键，slug 唯一 |
| post_tags | 文章的标签文本和顺序 | 外键关联文章，按 position 排序 |
| comments | 留言、审核状态、作者回复 | 外键关联文章，删除级联 |
| post_likes | 文章与匿名访客的点赞关系 | 文章与访客联合主键 |
| users | 管理员账户、密码哈希、角色、启用状态 | username 主键 |

分类直接放在文章字段中，没有独立 categories 表。Java 标签表也不是“tags 字典表 + 标准多对多中间表”，而是直接保存每篇文章的标签文本与顺序。

D1 将标签放在 posts.tags 的 JSON 文本里，用 json_each 筛选；没有 users 表，另有 rate_limits 表存限流状态。两种后端返回相近的 JSON，并不要求内部表结构一样。

**为什么用 Flyway？** 将表结构变化按版本管理，部署时可追踪哪些迁移已经执行。已应用的迁移不应随意改写，后续变化新增迁移。D1 使用自己的迁移文件和工具，不运行 Java Flyway。

**阅读量并发怎么处理？** 执行 `UPDATE posts SET view_count = view_count + 1`，由数据库原子更新，避免在应用里读出旧值再加一覆盖。当前是详情接口访问计数，可被刷新重复累加，不是独立访客 UV，也没有严格反刷。

**为什么修改文章不覆盖阅读量？** Java 更新文章 SQL 没有把旧对象里的 view_count 写回，避免编辑期间把其他请求新增加的阅读量覆盖掉。

**事务用在哪里？** 文章与标签一起保存、点赞修改后读取状态、评论审核或回复更新后读取结果等。事务主要保证相关操作的一致性；防止重复点赞的核心仍是唯一约束。

## 9. slug 和固定链接

slug 是文章 URL 里可读的标识，如 `/posts/taihe-half-day-slow-walk`。默认由标题规范化生成，冲突追加 `-2`、`-3`，数据库还有唯一约束。

编辑时没有提供新 slug，就保留已有 slug，避免改标题使旧分享链接失效。专门提供 `/api/posts/slug/{slug}`，避免纯数字 slug 被误当成文章 ID。

“先查 slug 是否存在、再保存”仍有并发竞态。数据库约束防止真正写入重复值；Cloudflare 将唯一冲突转换为 409，Java 未专门映射该冲突，可能走通用 500。这是可以改进的异常处理，不能声称两种实现完全一致。

## 10. Markdown、目录和前端状态

### Markdown

保存原始 Markdown，不能对正文随意 trim，否则可能破坏缩进、换行等语义。展示时 Markdown-It 解析，关闭原始 HTML，再用 DOMPurify 清洗渲染结果。

目录和正文标题 ID 来自同一份解析 token：遇到 heading_open 时读取标题文字，生成锚点并写回 token，同时放入目录数组。重复标题加数字后缀。这比在源文本里用正则另外扫一遍标题更容易保持一致。

### 请求竞态

用户先打开 A 再打开 B，A 请求可能更慢。如果不处理，B 已经展示后，A 又覆盖页面。文章页切换时取消旧请求，并递增 requestId；响应只有匹配当前 requestId 才能写状态。后台也用请求版本和取消控制器隔离登录、列表和修改请求。

只取消请求不够：已经返回或正在执行的异步后续处理仍可能运行，所以还需要版本检查。取消浏览器请求也不等于服务器撤销已执行的写入。

`api.js` 还有一个细节：旧后台请求返回 401 时，只有当前保存的 token 仍等于该请求使用的 token 才清除登录。否则用户刚完成的新登录可能被旧响应误删。

### 错误与未保存状态

请求统一设置 15 秒超时，保留 HTTP 状态，区分 404、401、超时和网络错误；返回体不符合 success/data 契约也视为异常。失败显示错误与重试，不拿演示文章伪装成功。

编辑器比较当前 draft 和初始快照判断是否有未保存修改，关闭、切换路由和关闭浏览器时提供提醒。这是离开保护，不是自动保存。

## 11. 必须诚实说明的性能边界

1. Java `PostService.search()` 现在把关键词、分类、标签、发布状态和分页都下推到 `JdbcPostRepository.search()`，由 SQL 的 `WHERE`、`COUNT`、`LIMIT/OFFSET` 完成；API 返回的分页结构对应真实数据库分页。
2. Java 文章列表不再逐篇 `loadTags`，而是用一条 `IN` 查询批量加载标签，消除了 N+1；列表仍返回正文和统计字段，文章很多时还可以继续做摘要 DTO。
3. Cloudflare 列表已使用 SQL WHERE、COUNT、LIMIT/OFFSET，但正文关键词搜索用 instr(lower(content), ...)，仍可能扫描很多数据，没有全文搜索引擎。
4. 前端 `fetchAllPosts` 会每页最多 100 篇逐页拉完，再本地筛选和归档。适合小博客，大内容库需要让当前查询和分页直接驱动服务器请求。
5. 评论接口返回完整列表，没有分页。阅读量每次详情访问写库，Cloudflare 限流也会写 D1，需要考虑平台读写和 CPU 额度。
6. `application-redis.yml` 只是配置文件；当前依赖和业务代码未实际接入 Redis，不可说“用 Redis 提升了查询性能”。

推荐回答：

> 当前先保证个人博客的功能和正确性。Java 端已经把筛选和分页下推到数据库，并批量加载标签；规模扩大后，我会让列表只返回摘要、前端按查询条件加载当前页，并为评论增加分页和反垃圾能力。之后根据慢查询和访问数据决定是否引入全文搜索、缓存或阅读量聚合，不会在没有测量的情况下声称已经支持高并发。

索引需要结合实际 WHERE 和 ORDER BY。Java 的 `V3__index_post_listing.sql` 增加了 `(status, created_at, id)`，匹配公开列表的状态过滤和 `created_at DESC, id DESC` 排序；V1 的 `(status, published_at)` 主要服务旧查询。D1 有 `(status, createdAt DESC, id DESC)`，更匹配其公开列表查询。

## 12. 安全和上线怎么回答

SQL 使用绑定参数，避免将用户输入直接拼入 SQL 值。Cloudflare 动态字段名来自内部选择的 id 或 slug；动态字段安全需要靠白名单，不能用值绑定来替代字段名校验。

生产 Java 会校验 JWT 密钥、管理员凭据、数据源和环境组合，避免携带开发账号或内存数据库上线。开发示例内容和生产内容分开，H2 文件库只是本地持久化。

开发时 Vite 将同源 `/api` 代理到后端。自建时 Nginx 提供 HTTPS、静态资源、API 反向代理和限流；history 路由通过 `try_files ... /index.html` 处理直接访问和刷新。线上 Cloudflare 由 Pages 托管静态资源、Functions 处理 API。

Cloudflare 的密码哈希和 JWT secret 保存在运行时 Secrets，前端 VITE 环境变量会进入浏览器产物，不能放管理员密码或签名密钥。

Cloudflare API 响应当前设为 no-store；不要说“所有 API 都自动经过 CDN 缓存”。静态资源可由平台分发，动态内容需要按是否含用户状态设计缓存策略。

目前没有图片上传、R2 对象存储、读者注册、多级评论、自动保存、SSR 或预渲染。前端更新标题和文章元信息，不等于所有爬虫都能像服务端渲染那样读取内容。

## 13. 测试怎么讲

不要只说“点了一遍页面”。仓库已有以下针对业务风险的测试：

| 测试范围 | 验证问题 | 代码位置 |
| --- | --- | --- |
| 发布生命周期 | 草稿不会出现在公开列表、分类标签，发布下架正确 | BlogApplicationTests.java |
| 服务端搜索与分页 | 关键词、分类、标签过滤，分页总数和草稿隔离 | BlogApplicationTests.java |
| 点赞并发与幂等 | 同一访客重复、并发请求只存一个点赞 | InteractionIntegrationTests.java |
| 评论审核和回复 | 待审核不公开，回复跟随可见性，非法状态被拒绝 | InteractionIntegrationTests.java |
| 持久化与迁移 | 重建应用上下文后文章、点赞、审核和回复仍在 | PersistenceRestartTests.java、InteractionPersistenceRestartTests.java |
| 生产配置 | 弱密钥、开发生产混用等错误配置被拒绝 | ProductionConfigurationValidatorTests.java |
| 前端 API | 公开请求不带管理员 token，旧 401 不清新会话，能拉后续分页 | frontend/src/services/api.test.js |
| Markdown 数据 | 原文保留，目录和标题一致，编辑字段转换正确 | frontend/src/utils/blog.test.js |
| Cloudflare API | D1 认证、发布、互动、迁移和限流 | cloudflare/test/*.test.mjs |

Java 并发点赞测试用 6 个工作线程提交 12 次相同点赞请求，验证返回状态和最终计数。这是正确性测试，不是压测或 QPS 基准。

面试前可运行 `backend` 的 `mvn test`、`frontend` 的 `npm test` 和 `npm run build`、`cloudflare` 的 `npm test`。本文只检查了源码与测试定义，没有替你执行这些验证，也没有验证真实 MySQL 生产运行。

## 14. 难点应该怎样组织回答

使用“问题 -> 原因 -> 做法 -> 证据 -> 局限”讲一个完整案例，而不是只报技术名词。

例一：重复点赞。用户双击或网络重试会产生重复请求；只在应用里先查后插会有竞态；用目标状态 PUT 和数据库联合主键处理；仓库有并发重试测试；匿名浏览器身份仍不能做到真人唯一。

例二：文章切换串页。A、B 请求完成顺序可能和发起顺序不同；使用 AbortController 和请求版本判断；源码在 ArticleView；解决前端旧响应覆盖，但不承诺取消已经发生的服务器写入。

例三：草稿泄漏。仅隐藏前端按钮不能阻止直接调用 API；公开接口始终执行发布状态检查，后台接口另行认证；发布生命周期和互动接口有测试；更复杂的多作者权限尚未实现。

这些是源码中存在的设计案例，不应编造“我线上遇到过严重事故”。若不是你亲自发现并解决，可以说“项目在这里采用了……，我理解它解决的是……”。

## 15. 面试前按这个顺序复习

1. 背熟 90 秒介绍，特别是“Java 方案”和“当前 Cloudflare 线上方案”的区别。
2. 画出文章请求链路，逐个解释 Controller、Service、Repository 的职责。
3. 亲自读 `PostService`、`JwtAuthenticationFilter`、`LikeService` 和两个 SQL 迁移文件。
4. 读 `api.js`、`ArticleView.vue` 和 `markdown.js`，能解释旧请求覆盖、token 隔离和 Markdown 清洗。
5. 准备演示：创建草稿 -> 前台不可见 -> 发布 -> 前台可见 -> 留言待审核 -> 后台批准 -> 前台可见 -> 重复点赞不增加。
6. 准备个人贡献：你实际负责什么、做过什么决策、验证过什么结果。没有可靠依据的开发时长、用户量、QPS 和性能提升比例不要写进简历。

优先学会解释“为什么”，比如为什么后端过滤草稿、为什么用联合主键、为什么 PUT 设置状态、为什么取消请求还要检查版本。面试官通常会沿着这些理由追问。
