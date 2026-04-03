# FrontEnd 中文详解

## 1. 项目定位

`D:\DigitalHealth\FrontEnd` 是一个基于 Jetpack Compose 的 Android 前端工程，服务于数字健康场景。它负责用户登录、家庭成员管理、健康画像、健康档案上传与查看、健康指标展示，以及健康问答等核心能力。

本次整理后的目标不是改产品功能，而是让代码结构更清晰、包划分更统一、文件命名更正式，方便后续继续开发和维护。

## 2. 顶层工程结构

### 2.1 Gradle 相关

- `build.gradle.kts`
  根工程构建配置。
- `settings.gradle.kts`
  工程模块声明。
- `app/build.gradle.kts`
  Android 应用模块配置。
- `gradle/libs.versions.toml`
  依赖版本管理。

### 2.2 业务代码位置

主要业务代码在：

- `app/src/main/java/cn/andrew/digitalhealth`

资源文件在：

- `app/src/main/res`

文档在：

- `docs/specs`

## 3. 当前代码分层

### 3.1 presentation 层

这是面向 UI 的一层，主要负责界面、导航、界面状态以及 UI 模型映射。

包含：

- `presentation/activity`
  Android Activity 入口。
- `presentation/navigation`
  Compose Navigation 路由注册。
- `presentation/ui`
  按业务域组织的 Compose 页面与组件。
- `presentation/viewmodel`
  页面状态与事件处理。
- `presentation/model`
  UI 模型。
- `presentation/mapper`
  Domain 到 UI 的映射。

### 3.2 domain 层

这是纯业务层，不直接依赖 Android UI。

包含：

- `entity`
- `repository`
- `request`
- `result`
- `usecase`

职责是定义业务对象、业务接口和业务动作。

### 3.3 data 层

这是数据实现层，负责把远程接口、本地数据库和业务层连接起来。

包含：

- `datasource/remote`
  远程 API 数据源。
- `datasource/local`
  本地数据源。
- `repository`
  仓库实现。
- `model`
  DTO 模型。
- `local/entity`
  Room 实体。
- `local/dao`
  Room DAO。
- `mapper`
  DTO / Entity 到 Domain 的映射。

### 3.4 core 层

用于放基础设施和工具能力：

- `network`
- `database`
- `logging`
- `session`
- `util`

### 3.5 di 层

使用 Hilt 提供依赖注入。

## 4. 本次整理后的 UI 结构

旧结构里存在这些问题：

- `presentation/view/common`
- `presentation/view/prof`
- `presentation/view/rep`
- `presentation/view/component`

这些目录既有业务页面，也有公共组件，还有历史缩写目录名，阅读成本比较高。

现在统一改为：

```text
presentation/ui
|- archive/screen
|- auth/screen
|- chat/component
|- chat/screen
|- common/component
|- home/screen
|- member/screen
|- metric/screen
|- organ/screen
`- profile/screen
```

这样的好处是：

- 看到目录就知道是哪个业务域
- 看到 `screen` 或 `component` 就知道职责
- 页面文件和复用组件不再混在一起
- 后续新增功能时更容易找到归属位置

## 5. 各业务目录说明

### 5.1 `presentation/ui/auth/screen`

文件：

- `AuthScreen.kt`

职责：

- 登录页
- 注册页
- 登录注册共用输入项

说明：

- 这类页面体量不大，放在同一个文件中仍然可接受
- 如果后续鉴权逻辑继续膨胀，可以再拆成 `LoginScreen.kt` 和 `RegisterScreen.kt`

### 5.2 `presentation/ui/home/screen`

文件：

- `HomeScreen.kt`

职责：

- 首页容器
- 顶部成员切换
- 首页 tab 切换
- 底部导航与拍照入口
- 上传进度悬浮卡片

说明：

- 它本质上是“首页总装配页”
- 页面内部再去组合健康画像、档案、指标、问答入口等内容

### 5.3 `presentation/ui/profile/screen`

文件：

- `ProfileScreen.kt`

职责：

- 我的页
- 主成员信息展示
- 家庭成员区域
- 设置与反馈入口

### 5.4 `presentation/ui/member/screen`

文件：

- `EditProfileScreen.kt`

职责：

- 新建成员
- 编辑成员基础信息
- 头像选择
- 出生日期选择

说明：

- 这个页面里还包含了若干仅服务于本页的子组件
- 例如头像选择底部弹窗、日期输入弹窗、通用行组件等

### 5.5 `presentation/ui/archive/screen`

文件：

- `UploadArchiveScreen.kt`
- `ArchiveTimelineScreen.kt`
- `ArchiveDetailScreen.kt`

职责拆分：

- `UploadArchiveScreen.kt`
  档案上传入口、拍照/选图/PDF 选择、报告类型选择。
- `ArchiveTimelineScreen.kt`
  健康档案列表与时间线展示。
- `ArchiveDetailScreen.kt`
  AI 解读详情、结构化信息、全屏图片预览。

### 5.6 `presentation/ui/metric/screen`

文件：

- `MetricsOverviewScreen.kt`
- `EditMetricsScreen.kt`
- `MetricDetailScreen.kt`

职责拆分：

- 指标总览
- 指标编辑
- 指标趋势详情

### 5.7 `presentation/ui/organ/screen`

文件：

- `HealthPortraitScreen.kt`
- `OrganDetailScreen.kt`

职责：

- 健康画像主页面
- 器官详情解读

### 5.8 `presentation/ui/chat/screen`

文件：

- `HealthQaEntryScreen.kt`
- `ChatScreen.kt`

职责：

- 问答入口卡片页面
- 聊天主页面

### 5.9 `presentation/ui/chat/component`

文件：

- `AudioPlayer.kt`
- `AudioRecorder.kt`

职责：

- 语音播放
- 语音录制

说明：

- 它们只服务聊天业务，因此不放到 `common/component`

### 5.10 `presentation/ui/common/component`

文件：

- `CameraActionPopup.kt`
- `CommonUiComponents.kt`

职责：

- 多业务共用的相机/相册/PDF 入口弹层
- 公共底部导航项
- 成员头像项
- 菜单卡片
- 统一文本色和基础 UI 常量
- 基础年龄计算方法

## 6. 导航关系

路由定义在：

- `presentation/navigation/AppNavigation.kt`

当前主要页面流转如下：

1. `auth/login`
   登录页。
2. `auth/register`
   注册页。
3. `member/profile`
   成员资料填写页。
4. `page/main`
   首页。
5. `page/profile`
   我的页。
6. `page/upload?uri={uri}`
   上传页。
7. `explain`
   档案 AI 解读详情页。
8. `organ_report/{organName}`
   器官详情页。
9. `chat`
   聊天页。
10. `edit_metrics`
   指标编辑页。
11. `metric_detail/{metricName}`
   指标详情页。

## 7. ViewModel 对应关系

### 7.1 `AuthViewModel`

负责：

- 登录
- 注册
- 账号密码状态

### 7.2 `MemberViewModel`

负责：

- 获取主成员
- 获取成员列表
- 切换选中成员
- 创建成员

### 7.3 `OrganViewModel`

负责：

- 拉取健康画像
- 提供器官异常/正常状态数据

### 7.4 `MetricViewModel`

负责：

- 加载成员指标
- 编辑常用指标
- 提供指标详情趋势数据

### 7.5 `UploadViewModel`

负责：

- 上传档案
- 管理上传任务
- 获取档案列表
- 获取 AI 解读详情

### 7.6 `ChatViewModel`

负责：

- 聊天会话管理
- 文本消息发送
- 图片消息发送
- 语音消息发送
- 语音播放状态同步

## 8. 常见页面协作方式

### 8.1 首页与共享 ViewModel

首页使用共享 ViewModel 管理当前成员和各业务内容：

- `MemberViewModel`
- `OrganViewModel`
- `UploadViewModel`
- `MetricViewModel`

这样做的好处是：

- 成员切换时，多块内容可以同步刷新
- 上传页、首页、详情页之间能共用同一份状态

### 8.2 档案详情页

档案详情页不会自己重新构造数据，而是依赖：

- 首页/时间线页中选中的 `selectedArchiveItem`
- `UploadViewModel` 中异步拉取到的详情数据

### 8.3 聊天页

聊天页中：

- UI 只负责展示消息和交互手势
- 真正的消息发送和播放状态统一交给 `ChatViewModel`
- 录音、播放由聊天专属组件处理

## 9. 为什么这样拆更合理

### 9.1 按业务域组织，比按历史缩写组织更容易理解

旧目录 `prof`、`rep`、`common` 需要先猜语义，阅读者不友好。

现在的目录名都是业务词：

- `archive`
- `metric`
- `organ`
- `profile`
- `member`

看到就知道归属。

### 9.2 `screen` 与 `component` 明确分责

这样可以避免：

- 页面容器与小组件混在一起
- 页面复用关系不清晰
- 公共组件被随意堆放

### 9.3 通用组件与业务组件分开

判断标准：

- 跨多个业务页复用，进入 `ui/common/component`
- 仅聊天使用，进入 `ui/chat/component`
- 仅当前页使用，可先放页面文件内部

## 10. 中文乱码修复说明

本次还处理了一部分前端源码中的中文乱码问题，重点修复范围包括：

- 导航页中的默认中文文案
- 聊天相关页面与 ViewModel 中的核心提示文案
- 成员编辑页的主要中文提示
- 档案时间线与档案详情页的关键文案
- 器官详情与健康画像中的关键文案

修复原则：

- 先修用户可见文案
- 再修会破坏 Kotlin 语法的乱码字符串
- 注释中的历史乱码不再继续扩散，后续可持续清理

## 11. 继续维护建议

### 11.1 新增页面时

先问自己两个问题：

1. 它属于哪个业务域？
2. 它是 `screen` 还是 `component`？

### 11.2 新增复用组件时

判断是否真的跨业务复用：

- 是，则放 `ui/common/component`
- 否，则留在业务目录

### 11.3 不建议再做的事情

- 不要重新引入 `prof/rep/common` 这类历史缩写目录
- 不要把 DTO 或 DAO 直接带入 UI
- 不要在 `ViewModel` 里直接调 Retrofit 或 Room

## 12. 快速定位表

如果你想找某块代码，可以按下面找：

- 登录注册：`presentation/ui/auth/screen`
- 首页：`presentation/ui/home/screen`
- 我的页：`presentation/ui/profile/screen`
- 成员信息编辑：`presentation/ui/member/screen`
- 健康档案：`presentation/ui/archive/screen`
- 健康指标：`presentation/ui/metric/screen`
- 健康画像：`presentation/ui/organ/screen`
- 健康问答：`presentation/ui/chat/screen`
- 通用组件：`presentation/ui/common/component`
- 路由：`presentation/navigation/AppNavigation.kt`
- ViewModel：`presentation/viewmodel`

## 13. 当前重构边界

这次重构刻意遵守了以下边界：

- 不改后端目录
- 不改数据库目录
- 不新增测试代码
- 不主动扩展用户功能
- 以结构规范化、命名规范化、乱码修复和可维护性提升为主

如果后续还要继续升级，建议优先做两件事：

1. 把仍然较大的页面文件继续拆成页面容器和局部组件文件。
2. 继续清理剩余注释中的历史乱码，统一成中文注释或简洁英文注释。
