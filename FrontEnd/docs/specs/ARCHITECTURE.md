# FrontEnd 架构说明

## 目标

当前 Android 前端继续遵循以下原则：

- MVVM
- Repository Pattern
- Clean Architecture
- Hilt 依赖注入
- UI 按业务域拆分，而不是按历史缩写拆分

## 分层结构

```text
presentation
|- activity
|- navigation
|- ui
|  |- auth
|  |- archive
|  |- chat
|  |- common
|  |- home
|  |- member
|  |- metric
|  |- organ
|  `- profile
|- viewmodel
|- model
`- mapper

domain
|- entity
|- request
|- result
|- repository
`- usecase

data
|- datasource
|  |- local
|  `- remote
|- local
|  |- dao
|  |- entity
|  `- mapper
|- model
|- mapper
`- repository

core
|- database
|- logging
|- network
|- session
`- util

di
`- hilt modules
```

## UI 组织规则

`presentation/ui` 按“业务域 + screen/component”划分：

- `auth/screen`
  登录、注册相关页面。
- `archive/screen`
  档案上传、档案时间线、AI 解读详情。
- `chat/screen`
  问答入口页、聊天主页面。
- `chat/component`
  聊天专用的音频播放与录音工具。
- `common/component`
  多业务复用的通用 UI 组件与样式常量。
- `home/screen`
  首页容器页与首页局部组合内容。
- `member/screen`
  成员创建与资料编辑页面。
- `metric/screen`
  指标总览、编辑、详情。
- `organ/screen`
  健康画像、器官详情。
- `profile/screen`
  我的页。

## 依赖方向

允许：

```text
ui/screen -> viewmodel
viewmodel -> usecase
usecase -> domain.repository
data.repository -> datasource/local/remote
mapper(data) -> domain
mapper(presentation) -> ui model
```

不允许：

- `domain -> data`
- `domain -> presentation`
- `data -> presentation`
- `ui -> repository`
- `viewmodel -> datasource`
- `ui -> data.model`

## 命名规则

- 页面文件优先使用正式业务名，例如 `ArchiveDetailScreen.kt`
- 组件文件使用职责名，例如 `CameraActionPopup.kt`
- 避免继续使用 `common/prof/rep` 这类历史缩写目录
- 通用可复用组件进入 `ui/common/component`
- 单业务专属组件优先留在对应业务目录下

## 维护要求

- 新增页面时先决定它属于哪个业务域
- 只有跨多个业务复用的组件才进入 `ui/common/component`
- 如果只是某一页内部使用，优先留在该页面文件或该业务目录内
- 发现中文乱码时必须直接修正文案，不要继续保留错误字符串
