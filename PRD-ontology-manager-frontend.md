# Ontology Manager 前端 PRD

## Problem Statement

后端 Ontology API 已完成（35 个端点覆盖 Property/Interface/ObjectType/LinkType/ActionType 的 CRUD、图谱查询、搜索、导入导出、版本快照），但业务建模者缺乏一个可视化的交互界面来高效地构建和维护业务领域模型。当前只能通过直接调用 REST API 或编写 JSON/YAML 文件来操作，这种方式：

- **认知负荷高**：无法直观看到实体间的关系拓扑，必须手动跟踪 ID 引用链
- **操作效率低**：创建关系需要先查询两端 ID、构造 JSON、发送请求，而不能在画布上直接拖拽连线
- **缺乏实时校验**：在提交前无法知道 Interface 合约是否满足、Property 引用是否存在
- **没有操作安全感**：缺少撤销/重做机制，误操作后需要手动修复

## Solution

**Ontology Manager 前端**是一个基于 React + react-flow 的单页可视化建模工具，提供：

1. **图谱画布**：以节点-边图展示全部业务类型，ObjectType 为矩形节点、LinkType 为有向边、ActionType 为可附着标记节点
2. **画布内编辑**：在画布上直接创建节点、拖拽连线创建关系、双击节点进入详情编辑
3. **详情编辑面板**：右侧滑出面板提供三类编辑器的完整表单配置，实时校验并即时保存
4. **通用能力栏**：全局搜索、命名空间/标签过滤、导入导出、版本快照管理
5. **操作安全感**：撤销/重做（命令模式）、未配置完成节点的视觉警告、快照自动创建

## User Stories

### A. 图谱画布

1. As a 业务建模者, I want 打开应用后看到一个无限画布，so that 可以自由地构建业务领域模型
2. As a 业务建模者, I want 在画布空白处双击或通过工具栏创建新的 ObjectType 节点，so that 可以开始定义业务对象
3. As a 业务建模者, I want 将鼠标悬停在 ObjectType 节点上时出现连线手柄，拖拽到另一个 ObjectType 上即可创建 LinkType，so that 我可以用直觉的方式定义实体间的关系
4. As a 业务建模者, I want 新创建的 LinkType 边自动弹出迷你配置面板（源/目标已填好，只需补充名称和基数），so that 关系创建流程不中断
5. As a 业务建模者, I want 在画布上看到 ActionType 节点附着在其绑定的目标（ObjectType 或 LinkType）旁边，so that 能直观理解操作的作用范围
6. As a 业务建模者, I want 用鼠标滚轮缩放画布、拖拽空白区域平移画布，so that 可以在全局视图和局部细节之间自如切换
7. As a 业务建模者, I want 画布提供「自动布局」按钮（力导向 / 层级布局可选），so that 手动整理图谱时有一个好的起点
8. As a 业务建模者, I want 画布自动保存节点位置到本地存储，下次打开时恢复布局，so that 不需要每次都重新整理

### B. 详情编辑面板

9. As a 业务建模者, I want 双击画布上的节点（或点击「编辑」按钮）打开右侧详情编辑面板，so that 可以完整配置该类型的属性
10. As a 业务建模者, I want 详情面板根据选中类型自动切换为 ObjectType / LinkType / ActionType 对应的编辑表单，so that 每种类型的专属字段都能配置
11. As a 业务建模者, I want 在 ObjectType 编辑器中：编辑 displayName/description/icon、添加/移除/排序 PropertyBinding、声明实现 Interface、设置 primaryKey/namespace/tags，so that 对象类型定义完整
12. As a 业务建模者, I want 在 PropertyBinding 列表中添加 Property 时通过搜索下拉框选择已有 Property 定义，并可为该绑定设置本地覆盖（必填、默认值、索引），so that 字段定义复用且灵活
13. As a 业务建模者, I want 在 LinkType 编辑器中：编辑 name、查看/修改源和目标 ObjectType、设置基数（1:1/1:N/N:M）、反向名称、双向/单向、语义标记（聚合/组合）、附加 Property，so that 关系语义完整
14. As a 业务建模者, I want 在 ActionType 编辑器中：编辑 name/description、选择绑定目标类型和具体目标、定义参数列表（参数名 + Property 引用 + 是否必填 + 默认值）、设置前置条件/副作用/必需角色，so that 操作语义完整
15. As a 业务建模者, I want 编辑面板中的修改自动触发后端保存（PUT 请求），并显示保存状态指示器，so that 工作成果不会因忘记保存而丢失
16. As a 业务建模者, I want 关闭编辑面板时光标回到画布，画布上对应节点高亮一次，so that 修改后的实体在图谱中容易定位

### C. ObjectType 编辑器增强

17. As a 业务建模者, I want 在 ObjectType 编辑器中查看该对象的所有入边和出边 LinkType 列表（点击可跳转到对应 LinkType 的详情），so that 我理解该对象在图谱中的关系拓扑
18. As a 业务建模者, I want 在 ObjectType 编辑器中查看绑定到该对象的所有 ActionType 列表，so that 我理解可以对该对象执行什么操作
19. As a 业务建模者, I want 在 ObjectType 编辑器中看到 Interface 合约满足状态（绿色 ✓ 或红色 ✗ + 缺失的 Property 列表），so that 能立即发现合约缺失
20. As a 业务建模者, I want 删除 ObjectType 时如果被 LinkType 或 ActionType 引用，系统弹出确认对话框列出所有引用者并阻止删除，so that 不会误删导致数据不一致

### D. 属性与接口注册表

21. As a 业务建模者, I want 通过工具栏打开「Property Registry」面板查看所有 Property 定义（表格列表，可按数据类型过滤），so that 可以浏览和管理全局字段定义
22. As a 业务建模者, I want 在 Property Registry 中创建/编辑/删除 Property，并实时看到 refCount 和「被哪些类型引用」的详情，so that 修改前可以评估影响面
23. As a 业务建模者, I want 为 Property 定义数据类型和校验规则时提供可视化的规则编辑器（字符串→正则/长度、枚举→值列表、数组→元素类型），so that 校验规则配置直观不出错
24. As a 业务建模者, I want 通过工具栏打开「Interface Registry」面板查看所有 Interface 定义，so that 可以浏览和管理接口契约
25. As a 业务建模者, I want 在 Interface Registry 中创建/编辑/删除 Interface 并查看哪些 ObjectType 实现了该 Interface 及其合约满足状态，so that 可以了解契约的采用情况

### E. 搜索与导航

26. As a 业务建模者, I want 在顶栏搜索框中输入关键词后看到匹配的 ObjectType/LinkType/ActionType 实时列表（按类型分组），点击结果后画布自动定位到对应节点并高亮，so that 大型图谱中也能快速导航
27. As a 业务建模者, I want 点击搜索结果的 LinkType 时画布同时高亮其源/目标 ObjectType 节点和连接边，so that 我能看到关系的完整上下文
28. As a 业务建模者, I want 按命名空间或标签过滤画布节点（通过顶栏下拉框或标签输入），未匹配的节点变半透明或隐藏，so that 可以聚焦特定子域

### F. 导入导出与快照

29. As a 业务建模者, I want 通过「导入」按钮上传 JSON 或 YAML 文件（或粘贴内容），选择 merge 或 replace 策略后执行导入，so that 可以跨环境迁移或批量初始化
30. As a 业务建模者, I want 导入前系统预览导入内容并提示将要创建/跳过的实体数量，so that 我在执行前能确认影响
31. As a 业务建模者, I want 通过「导出」按钮下载当前全部 Ontology 定义为 JSON 或 YAML 文件，so that 可以版本控制或与 CI/CD 集成
32. As a 业务建模者, I want 通过工具栏打开「快照管理」面板查看所有历史快照列表（版本标签、描述、时间），so that 可以了解变更历史
33. As a 业务建模者, I want 手动创建命名快照（输入版本标签和描述），so that 重要里程碑可以标记保存
34. As a 业务建模者, I want 执行 replace 导入时系统自动创建「auto-before-replace」快照，so that 即使导入出错也有回滚点

### G. 操作安全与反馈

35. As a 业务建模者, I want 在画布上看到未配置完成的节点（如 ObjectType 没有绑定任何 Property、LinkType 使用了默认基数）上有黄色警告三角标记，so that 能快速发现建模缺口
36. As a 业务建模者, I want 使用 Ctrl+Z / Ctrl+Shift+Z（或 Mac 上 Cmd+Z / Cmd+Shift+Z）撤销/重做画布和编辑操作，so that 不怕误操作
37. As a 业务建模者, I want 对可能破坏数据完整性的操作（如删除被引用的实体、replace 导入）系统弹出确认对话框，so that 我不会无意造成损失
38. As a 业务建模者, I want 所有 API 操作失败时在右上角显示 toast 错误消息（包含错误详情），so that 我能立即知道问题所在
39. As a 业务建模者, I want 查看「Statistics」面板（工具栏按钮触发）显示各类实体数量统计，so that 可以快速了解 Ontology 规模

## Implementation Decisions

### 技术选型

- **框架**: React 18+ TypeScript
- **画布库**: @xyflow/react (原 react-flow) — 成熟的节点-边画布库，支持自定义节点/边渲染、内置缩放平移
- **状态管理**: Zustand — 轻量无模板，适合画布状态 + 实体缓存的组合
- **HTTP 客户端**: TanStack Query (React Query) — 处理缓存、后台重取、乐观更新、加载/错误状态
- **表单**: React Hook Form + Zod — 类型安全的表单校验
- **UI 组件库**: Tailwind CSS + Headless UI (或 shadcn/ui) — 定制化程度高，避免 UI 库风格与建模工具不协调
- **Toast**: sonner 或 react-hot-toast
- **测试**: Vitest + React Testing Library + MSW (Mock Service Worker)

### 模块架构

**通用能力模块（零 UI 依赖，可独立单测）：**

1. **API Client** (`api/`)
   - 封装全部 35 个 REST 端点
   - 每个端点一个类型化函数：`api.objectTypes.create(req): Promise<ObjectTypeResponse>`
   - 统一的错误处理和请求/响应类型转换
   - 测试：用 MSW 模拟全部端点

2. **Graph Layout Engine** (`engine/layout.ts`)
   - 输入：`GraphData`（节点列表 + 边列表 + 布局选项）
   - 输出：`LayoutResult`（每个节点的 `{x, y}` 坐标）
   - 算法：Dagre（层级布局）+ d3-force（力导向布局）
   - 纯函数，无 React 依赖，无副作用
   - 测试：给定输入验证坐标计算结果

3. **Undo/Redo Stack** (`engine/undo-redo.ts`)
   - 命令模式：每个可逆操作封装为 `Command { execute(), undo() }`
   - 维护命令历史栈（最多 50 步）
   - 支持事务（多个命令合并为一个 undo 单元）
   - 测试：执行/撤销/重做序列验证状态一致性

4. **Validation Engine** (`engine/validation.ts`)
   - 客户端校验规则镜像后端约束
   - `validateCreatePropertyRequest(req): ValidationResult`
   - Property id 格式 `/^[a-z][a-z0-9._]{0,254}$/`
   - 必填字段检查、枚举值范围检查
   - 测试：合法/非法输入断言

5. **Canvas State Manager** (`store/canvas-store.ts`)
   - Zustand store：选中节点 ID、视口 `{x, y, zoom}`、脏标记集合
   - 不存储实体数据（实体由 React Query 缓存管理）
   - 提供 `selectNode(id)`, `deselectAll()`, `setViewport(v)` 操作
   - 测试：状态转换断言

**UI 组件模块：**

6. **Graph Canvas** (`components/canvas/`)
   - 基于 `@xyflow/react` 的 `<ReactFlow>` 封装
   - 自定义节点类型：`ObjectTypeNode`（圆角矩形，显示 displayName + icon + 警告标记）、`ActionTypeNode`（小标记节点，附着在目标旁）
   - 自定义边类型：`LinkTypeEdge`（有向箭头，标签显示 name + 基数标记）
   - 交互：双击节点→打开编辑面板；拖拽连线手柄→创建 LinkType；右键菜单→删除/编辑
   - 画布背景网格 + 小地图（react-flow 内置 Minimap）

7. **Detail Panel** (`components/panels/`)
   - `<ObjectTypeEditor>` — 基于 `CreateObjectTypeRequest` 和 `UpdateObjectTypeRequest` 的表单
   - `<LinkTypeEditor>` — 包含源/目标 ObjectType 选择器、基数选择器、语义选择器
   - `<ActionTypeEditor>` — 包含目标类型/目标 ID 选择器、参数列表编辑器、前置条件/副作用 JSON 编辑器
   - 共有子组件：`<PropertyBindingEditor>` — 搜索选择 Property + 本地覆盖约束配置
   - 自动保存：表单字段 onBlur 触发 PUT，显示保存状态指示器

8. **Toolbar** (`components/toolbar/`)
   - `<SearchBox>` — 全局搜索输入框，下拉显示分组结果
   - `<FilterControls>` — 命名空间选择器 + 标签输入
   - `<ToolbarActions>` — 按钮组：新建节点、自动布局、导入、导出、快照、统计

9. **Modals** (`components/modals/`)
   - `<ImportModal>` — 上传/粘贴 JSON/YAML，选择策略，预览导入内容
   - `<SnapshotManager>` — 快照列表，手动创建快照表单
   - `<StatsPanel>` — 实体数量统计卡片
   - `<PropertyRegistry>` — Property 表格列表 + CRUD 表单
   - `<InterfaceRegistry>` — Interface 表格列表 + CRUD 表单

### 数据流

```
User Interaction → Canvas Component → Optimistic Update (React Query)
                                     ↓
                               API Client (typed fetch)
                                     ↓
                               Backend REST API
                                     ↓
                          React Query invalidates cache → UI re-render
```

- **实体数据**由 React Query 管理（缓存 key: `['objectTypes', id]`）
- **画布状态**（选中、视口）由 Zustand 管理，不参与服务端同步（视口仅 localStorage）
- **Undo/Redo** 截获会修改服务端状态的 Command，记录其反向操作

### 路由设计

单页应用，无需客户端路由。应用启动即进入画布主界面，所有功能通过面板和模态框承载。

如果需要深层链接（如分享某个 ObjectType 的详情），可后续添加 URL hash 路由（如 `#/object-type/user`），当前期不实现。

### 画布节点渲染策略

- ObjectType: 矩形节点 `160×80px`，显示 icon (左) + displayName (中) + 警告三角 (右，条件显示)
- LinkType: 有向 SVG 边，标签显示 name，可选标签显示基数（如 `1:N`）
- ActionType: 小菱形节点 `40×40px`，附着在目标 ObjectType 节点右下方 20px 偏移处
- 选中节点: 蓝色发光边框
- 过滤未匹配节点: `opacity: 0.2` 半透明
- 未配置完成警告条件：
  - ObjectType: propertyBindings 为空 或 声明的 Interface 有缺失 Property
  - LinkType: 使用默认基数（ONE_TO_MANY）且未设置 reverseName
  - ActionType: parameters 为空

## Testing Decisions

### 测试原则

- 只测试外部行为和公开接口，不测试内部实现细节
- 组件测试模拟用户交互（点击、输入、拖拽），验证 UI 状态变化和 API 调用
- API Client 测试用 MSW 拦截网络请求，验证请求体和响应处理
- 纯逻辑模块（引擎层）用纯函数测试，不需要 DOM

### 需测试的模块

| 模块 | 测试类型 | 测试内容 |
|------|---------|----------|
| API Client | 单元 + 集成 | 每个端点函数：正确请求体、响应解析、错误处理 |
| Graph Layout Engine | 单元 | 给定输入图谱 → 输出合理坐标、无重叠、连线最短 |
| Undo/Redo Stack | 单元 | 执行→撤销→重做序列、栈溢出处理、事务合并 |
| Validation Engine | 单元 | 各类请求的合法/非法输入断言 |
| Graph Canvas | 组件 | 渲染节点/边、点击选中、双击打开面板、拖拽连线 |
| Detail Panel | 组件 | 表单渲染、字段校验、自动保存触发、数据回填 |
| Toolbar | 组件 | 搜索输入→结果显示、过滤→画布节点变化 |
| Import/Export Modal | 组件 | 文件上传、格式自动检测、策略选择、预览显示 |
| 端到端旅程 | 集成 | 创建 Property → ObjectType → LinkType → 图谱刷新 → 搜索定位 |

### 测试工具

- **Vitest** — 单元测试运行器（与 Vite 集成好）
- **React Testing Library** — 组件测试
- **MSW (Mock Service Worker)** — 拦截 HTTP 请求，返回模拟数据
- **@testing-library/user-event** — 模拟用户交互

## Out of Scope

- 用户认证与权限管理（RBAC）— 后续迭代
- URL 路由与深层链接 — 当前期
- 协作编辑（多人同时在线编辑同一 Ontology）— 后续迭代
- 版本 diff 对比（两个快照之间的差异可视化）— 当前期，后端快照存储已完成，diff 展示后续
- 移动端适配 — 建模工具仅桌面端
- 主题切换（暗色模式）— 后续迭代
- 国际化（i18n）— 当前期仅中文界面
- 实际的撤销/重做后端同步 — 后端无需感知撤销/重做，所有状态变更即最终提交
- Schema 变更的迁移脚本生成 — 后续迭代

## Further Notes

- 前端与后端通过 REST API 完全解耦，原则上任何满足 API 契约的后端实现都可以与此前端配合
- Property 的「修改后所有引用处同步更新」由后端保证（Property 定义修改后，所有引用处读取最新值），前端无需额外处理
- 导入/导出功能依赖后端的 JSON/YAML 序列化能力，前端仅负责文件传输和格式检测
- 快照数据中的 `OntologyExport` 完整 JSON 可通过导入接口直接恢复，前端在快照详情中展示实体数量摘要而非完整 JSON
- 画布自动布局在节点数超过 200 时可能性能下降，当前期目标为 100 节点以内流畅运行
- 本期优先实现最核心的画布 + 详情编辑体验（User Stories A1-A3, B9-B11, E26），剩余功能按优先级分批交付

### 建议交付批次

**第一批（MVP）:** 画布渲染 + ObjectType CRUD + 搜索
- Story A1, A2, B9, B10, B11, E26, G35

**第二批:** LinkType 画布连线 + 详情编辑
- Story A3, A4, A7, B12, B13, C17, F31

**第三批:** ActionType 节点 + 面板
- Story A5, B14, C18

**第四批:** 导入导出 + 快照 + 撤销重做
- Story A6, A8, F29-F34, G36-G37

**第五批:** Property/Interface 注册表面板
- Story D21-D25, C19, C20, E27, E28
