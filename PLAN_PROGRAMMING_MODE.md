# 编程模式功能扩展 & 代码优化方案

## 一、现状分析

### 当前已完成的功能
| 功能 | 文件 | 状态 |
|------|------|------|
| 模式切换（伴侣/编程/专家） | MainScreen.kt | ✅ 完成 |
| 侧边栏编程菜单（代码片段 + 工作台） | MainScreen.kt | ✅ 完成 |
| 编程模式 System Prompt | AlinRepository.kt | ✅ 完成 |
| JSON 格式化工具 | ChatScreens.kt | ✅ 基础完成 |
| 模拟终端 | ChatScreens.kt | ✅ 基础完成（仅5个命令） |
| 正则测试器 | ChatScreens.kt | ✅ 完成 |
| 代码块渲染（深色+复制） | ChatScreens.kt | ✅ 基础完成（无语法高亮） |
| 数据实体定义 | Entities.kt | ✅ 完成 |
| ViewModel CRUD | WorkspaceViewModels.kt | ✅ 完成 |

### 核心问题
1. **工作台主页是空壳**：WorkspaceHomeScreen 只显示"准备就绪"占位文字
2. **代码片段页面未接数据**：SnippetListScreen 有 UI 框架但未绑定 SnippetViewModel
3. **无语法高亮**：代码块只用统一灰色等宽字体，无关键字/字符串/注释着色
4. **工具栏"文档""配置""Web搜索"无点击事件**：只有图标和标签，onClick 为空
5. **模拟终端过于简单**：只支持 help/clear/date/whoami/ping 五个命令
6. **缺少实用开发工具**：Base64、URL编解码、Hash生成、颜色转换等
7. **无代码片段收藏/从聊天保存功能**

---

## 二、功能扩展方案

### 2.1 工作台主页改造（WorkspaceHomeScreen）

将空壳页面改造为**开发仪表盘**，包含以下卡片模块：

```
┌─────────────────────────────────┐
│  开发工作台                    ≡ │
├─────────────────────────────────┤
│  ┌──────────┐ ┌──────────┐      │
│  │ 📝 代码   │ │ 📁 项目   │      │
│  │ 片段: 12  │ │ 数量: 3   │      │
│  └──────────┘ └──────────┘      │
│                                  │
│  ┌─ 快捷工具 ─────────────────┐  │
│  │ JSON │ 终端 │ 正则 │ Base64│  │
│  │ Hash │ 颜色 │ Diff │ 更多  │  │
│  └────────────────────────────┘  │
│                                  │
│  ┌─ 最近片段 ─────────────────┐  │
│  │ Kotlin - 3分钟前            │  │
│  │ Python - 1小时前            │  │
│  └────────────────────────────┘  │
│                                  │
│  ┌─ 知识卡片（待复习）─────────┐  │
│  │ 待复习: 5 张 │ 已掌握: 23   │  │
│  └────────────────────────────┘  │
└─────────────────────────────────┘
```

**改动文件**：WorkspaceScreens.kt
**依赖注入**：需要在 NavHost 中传入 SnippetViewModel、ProjectViewModel、FlashcardViewModel

### 2.2 代码片段页面完善（SnippetListScreen）

将占位页面改造为**完整的代码片段管理器**：

**功能清单**：
- 列表展示：按分类/语言分组，显示标题、语言标签、时间、代码预览（前2行）
- 搜索过滤：实时搜索标题和内容
- 新建片段：弹出编辑对话框（标题、语言下拉选择、分类、内容）
- 编辑/删除：长按弹出操作菜单
- 语言图标：根据 language 字段显示对应语言的彩色标签
- 分类标签栏：顶部横向滚动的分类筛选 Chips
- 空状态：引导用户新建第一个片段

**改动文件**：
- WorkspaceScreens.kt（UI 重构）
- NavHost 传入 SnippetViewModel

### 2.3 语法高亮引擎

为 MarkdownMessage 中的代码块添加**轻量级语法高亮**：

**支持语言**：Kotlin、Java、Python、JavaScript/TypeScript、JSON、XML/HTML、Shell/Bash、SQL

**实现方案**：
- 使用正则词法分析，不引入外部依赖
- 高亮规则：
  - 关键字（fun, val, if, for, class...）→ 紫色 `#C586C0`
  - 字符串（"..."、'...'、`...`）→ 橙色 `#CE9178`
  - 注释（//、#、/* */）→ 绿色 `#6A9955`
  - 数字 → 浅蓝 `#B5CEA8`
  - 函数名/注解 → 黄色 `#DCDCAA`
  - 类型名 → 青色 `#4EC9B0`

**改动文件**：ChatScreens.kt —— 新增 SyntaxHighlighter 工具类 + 修改 MarkdownMessage 代码块渲染

### 2.4 工具栏功能补全

当前编程模式工具栏中 "文档"、"Web搜索"、"配置" 三个工具没有 onClick 事件，需要补全：

| 工具 | 功能 | 实现方式 |
|------|------|---------|
| 文档 | 打开代码片段管理页 | 导航到 snippet_list |
| Web搜索 | 调用浏览器搜索选中/输入的文本 | Intent.ACTION_WEB_SEARCH |
| 配置 | 打开编程模式设置面板 | 新增 SettingsDialog |

### 2.5 新增开发工具

在工具栏或工作台中增加以下实用工具：

#### 2.5.1 Base64 编解码
```
输入: Hello World
编码: SGVsbG8gV29ybGQ=
解码: Hello World
```

#### 2.5.2 URL 编解码
```
输入: https://example.com/path?q=你好
编码: https%3A%2F%2Fexample.com%2Fpath%3Fq%3D%E4%BD%A0%E5%A5%BD
```

#### 2.5.3 Hash 生成器
```
输入: test
MD5:    098f6bcd4621d373cade4e832627b4f6
SHA1:   a94a8fe5ccb19ba61c4c0873d391e987982fbbd3
SHA256: 9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08
```

#### 2.5.4 颜色转换器
```
输入: #FF6B35
RGB:  rgb(255, 107, 53)
HSL:  hsl(16, 100%, 60%)
```

#### 2.5.5 时间戳转换
```
输入: 1700000000
日期: 2023-11-14 22:13:20
```

**实现方案**：统一的 DevToolDialog，通过 Tab 切换不同工具

**改动文件**：ChatScreens.kt（新增 DevToolsDialog）

### 2.6 从聊天保存代码片段

在 AI 回复的代码块上新增 **"保存为片段"** 按钮：

- 代码块右上角原有 "复制" 按钮，旁边新增 "保存" 图标
- 点击后弹出保存对话框：自动填充语言类型、允许编辑标题和分类
- 自动检测代码块语言（从 ``` 后的语言标记提取）

**改动文件**：
- ChatScreens.kt（MarkdownMessage 代码块区域增加保存按钮）
- 需要 SnippetViewModel 的引用或通过 lambda 回调

### 2.7 模拟终端增强

扩展 TerminalDialog 支持更多命令：

| 命令 | 功能 |
|------|------|
| help | 显示帮助信息 |
| clear | 清屏 |
| date | 显示当前时间 |
| whoami | 用户信息 |
| ping [host] | 模拟 ping |
| ls [path] | 列出文件（读取 app filesDir） |
| cat [file] | 查看文件内容 |
| echo [text] | 输出文本 |
| calc [expr] | 简单计算器（加减乘除） |
| uuid | 生成 UUID |
| rand [min] [max] | 生成随机数 |
| history | 显示命令历史 |
| theme [name] | 切换终端主题（green/amber/blue/white） |

**改动文件**：ChatScreens.kt —— TerminalDialog 扩展

### 2.8 项目管理（ProjectScreen）

新增项目管理页面，激活 ProjectEntity 的使用：

**功能**：
- 项目列表：显示项目名称、描述、最后活跃时间
- 新建项目：填写名称、描述、项目上下文（架构说明）
- 项目详情：查看关联文件列表、编辑上下文
- **上下文注入**：选择项目后，AI 对话自动注入项目上下文到 System Prompt

**导航入口**：侧边栏新增 "项目管理" 菜单项

**改动文件**：
- WorkspaceScreens.kt（新增 ProjectListScreen、ProjectDetailScreen）
- MainScreen.kt（侧边栏新增菜单项 + 路由注册）
- AlinRepository.kt（对话时注入项目上下文）

---

## 三、代码优化方案

### 3.1 WorkspaceScreens.kt 重构

**当前问题**：
- 文件只有 117 行，两个占位 Composable
- 未接入任何 ViewModel
- 硬编码颜色 `Color(0xFFF2F3F7)`

**优化内容**：
- 接入 SnippetViewModel、ProjectViewModel、FlashcardViewModel
- 使用 `ScreenGradientBackground()` 统一背景
- 添加进入/退出动画
- 使用 `GlassCard` 等已有组件保持风格一致

### 3.2 ChatScreens.kt 工具对话框拆分

**当前问题**：
- JsonFormatDialog、TerminalDialog、RegexTestDialog 全部内联在 ChatScreens.kt 中
- ChatScreens.kt 已超过 2100 行，职责过重

**优化方案**：
- 将三个工具对话框 + 新增的 DevToolsDialog 抽取到独立文件 `DevToolDialogs.kt`
- ChatScreens.kt 只保留对话框的调用状态管理
- 预计减少 ChatScreens.kt 约 200 行

### 3.3 编程模式 System Prompt 优化

**当前 Prompt 的问题**：
- 过于简短，只有 3 条规则
- 没有指定输出格式偏好
- 没有项目上下文注入能力

**优化内容**：
```
当前处于【编程模式】：
你是一位精通各种语言的首席软件架构师。

规则：
1. 优先给出高质量、可运行的代码实现，附带简要说明。
2. 代码必须用 ```语言名 包裹，如 ```kotlin。
3. 回复使用 Markdown 格式：标题、列表、粗体、代码块。
4. 如果用户提供了项目上下文，回复需与项目架构保持一致。
5. 严禁使用情感类表情包标签。
6. 对于复杂问题，先给出方案分析，再给出实现代码。

{如果有项目上下文}
当前项目：{project.name}
项目描述：{project.description}
架构说明：{project.contextPrompt}
```

### 3.4 代码块渲染优化

**当前问题**：
- 代码块宽度固定 `fillMaxWidth()`，在大屏上过宽
- 语言标签只显示 "Code"，不显示实际语言
- 无行号显示

**优化内容**：
- 代码块宽度适配内容（`widthIn(max = 600.dp)`）
- 从 ``` 后提取语言名显示在标签栏
- 可选行号显示（通过设置控制）
- 长代码块可折叠（超过 20 行默认折叠，点击展开）

### 3.5 SnippetEntity 增强

**新增字段**：
```kotlin
val isFavorite: Boolean = false,     // 收藏标记
val usageCount: Int = 0,             // 使用次数（用于排序）
val lastUsedAt: Long = 0,            // 最后使用时间
val description: String = "",        // 片段描述
```

**数据库迁移**：version 36 → 37，ALTER TABLE 添加新列

---

## 四、实施优先级

| 优先级 | 任务 | 预计改动量 | 价值 |
|--------|------|-----------|------|
| P0 | 代码片段页面数据绑定 | 小 | 🔥 核心功能激活 |
| P0 | 工具栏 onClick 补全 | 小 | 🔥 功能完整性 |
| P1 | 语法高亮引擎 | 中 | ⭐ 视觉体验大幅提升 |
| P1 | 工作台主页改造 | 中 | ⭐ 编程模式入口价值 |
| P1 | 代码块渲染优化 | 小 | ⭐ 可读性提升 |
| P2 | 新增开发工具集 | 中 | 💡 实用性增强 |
| P2 | 从聊天保存代码片段 | 小 | 💡 工作流打通 |
| P2 | 模拟终端增强 | 小 | 💡 趣味性+实用性 |
| P3 | 项目管理页面 | 大 | 🎯 高级功能 |
| P3 | System Prompt 优化 | 小 | 🎯 AI 回复质量 |
| P3 | 工具对话框文件拆分 | 中 | 🔧 代码可维护性 |

---

## 五、涉及文件清单

| 文件 | 改动类型 | 说明 |
|------|---------|------|
| WorkspaceScreens.kt | 重构 | 工作台主页 + 代码片段页 + 项目页 |
| ChatScreens.kt | 修改 | 语法高亮 + 工具补全 + 代码块保存 |
| MainScreen.kt | 修改 | 侧边栏新增菜单项 + 路由 |
| WorkspaceViewModels.kt | 小改 | 增加搜索/筛选方法 |
| Entities.kt | 小改 | SnippetEntity 新增字段 |
| Daos.kt | 小改 | 新增搜索查询 |
| AlinRepository.kt | 小改 | System Prompt 优化 + 项目上下文注入 |
| AppDatabase.kt | 小改 | version 升级 + 迁移 |
| DevToolDialogs.kt | 新建 | 开发工具对话框（从 ChatScreens 拆分） |
