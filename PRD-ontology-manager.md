## Problem Statement

用户需要在其数据资产之上构建一个统一的语义层（Ontology），从而用业务语言而非技术语言来描述和操作数据。当前缺乏一个集中的工具来：

- 以可视化方式定义和管理业务对象（ObjectType）、对象间关系（LinkType）、可执行操作（ActionType）
- 在对象、关系、Action 之间复用字段定义（Property），避免重复建模
- 通过接口契约（Interface）约束对象类型的字段一致性
- 在统一的图谱视图中编辑业务模型全貌，而非在一堆孤立表单中来回切换

## Solution

**Ontology Manager** 是一个面向业务建模的 Ontology 服务，提供：

1. **图谱画布（Ontology Manager）**：以节点-边的图形化方式展示和管理整个业务领域模型。用户可在画布上增删对象节点、关系边、Action 节点，形成完整的业务知识图谱
2. **三类隔离编辑器**：ObjectType Editor、LinkType Editor、ActionType Editor 各自独立，点开对应节点后可进行详细属性配置
3. **可复用字段基础设施**：Property Registry 和 Interface Registry 提供跨类型的字段/接口定义复用，避免每个类型重复定义相同的字段结构

## User Stories

### 图谱画布（Ontology Manager）

1. As a 业务建模者, I want 在一个无限画布上创建和摆放 ObjectType、LinkType、ActionType 节点, so that 我可以直观地构建业务领域的整体模型
2. As a 业务建模者, I want 在画布上拖拽连线两个 ObjectType 节点来创建 LinkType, so that 我可以用直觉的方式定义实体间的关系
3. As a 业务建模者, I want 缩放和平移画布, so that 我可以同时查看全局视图或聚焦某个子域
4. As a 业务建模者, I want 按命名空间或标签过滤画布上的节点, so that 大型图谱中也能快速定位到目标
5. As a 业务建模者, I want 画布自动布局（力导向/层级）, so that 手动整理图谱时有一个好的起点
6. As a 业务建模者, I want 撤销/重做画布操作, so that 我不怕误操作导致数据丢失
7. As a 业务建模者, I want 导入/导出领域模型为 JSON/YAML, so that 可以跨环境迁移或与 CI/CD 集成
8. As a 业务建模者, I want 在画布上看到未配置完成的节点有视觉警告标记, so that 能快速发现建模缺口

### ObjectType 编辑

9. As a 业务建模者, I want 点开一个 ObjectType 节点进入详情编辑, so that 我可以配置该对象类型的属性、接口、约束
10. As a 业务建模者, I want 为 ObjectType 添加/移除/排序 Property, so that 我可以精确控制对象的字段结构
11. As a 业务建模者, I want 为 ObjectType 标记实现了哪些 Interface, so that 系统可以校验该类型是否满足接口契约
12. As a 业务建模者, I want 为 Property 设置必填、默认值、索引等约束, so that 数据质量可以在建模阶段得到保障
13. As a 业务建模者, I want 查看 ObjectType 的所有入边和出边 LinkType, so that 我能理解该对象在整个图谱中的关系拓扑
14. As a 业务建模者, I want 查看 ObjectType 上绑定的所有 ActionType, so that 我能理解对该对象可以执行什么操作
15. As a 业务建模者, I want 设置 ObjectType 的显示名称、描述、图标, so that 在图谱中能直观区分不同类型

### LinkType 编辑

16. As a 业务建模者, I want 点开一条 LinkType 边进入详情编辑, so that 我可以配置该关系的源/目标类型、基数和属性
17. As a 业务建模者, I want 为 LinkType 指定源 ObjectType 和目标 ObjectType, so that 系统能校验连接合法性
18. As a 业务建模者, I want 为 LinkType 设置基数约束（1:1, 1:N, N:M）, so that 业务规则在关系层得到保障
19. As a 业务建模者, I want 为 LinkType 附加 Property（如 created_at, role）, so that 关系本身携带业务信息
20. As a 业务建模者, I want 设置 LinkType 为双向/单向以及反向名称, so that 语义在正向和反向查询时都清晰
21. As a 业务建模者, I want 将 LinkType 标记为聚合边（aggregation）或组合边（composition）, so that 可以表达实现级别的语义差异

### ActionType 编辑

22. As a 业务建模者, I want 点开一个 ActionType 节点进入详情编辑, so that 我可以配置操作的参数、前置条件、副作用
23. As a 业务建模者, I want 为 ActionType 绑定到目标 ObjectType（或 LinkType）, so that 操作的作用域明确
24. As a 业务建模者, I want 为 ActionType 定义参数列表（复用 Property 定义）, so that 调用方知道需要传入什么
25. As a 业务建模者, I want 为 ActionType 定义前置条件（precondition）, so that 不合规的调用在语义层就被拦截
26. As a 业务建模者, I want 为 ActionType 定义副作用（effect）, so that 操作对数据的影响是声明式的且可审计
27. As a 业务建模者, I want 设置 ActionType 的权限要求（如需要特定角色）, so that 安全控制可以提前建模

### Property Registry（字段复用定义）

28. As a 业务建模者, I want 创建一个全局 Property 定义并指定其数据类型和校验规则, so that 多个 ObjectType/LinkType/ActionType 可以复用它
29. As a 业务建模者, I want 编辑一个 Property 定义后所有引用处同步更新, so that 字段变更不需要逐个修改
30. As a 业务建模者, I want 查看一个 Property 被哪些 Type 引用, so that 我可以评估修改的影响范围
31. As a 业务建模者, I want 为 Property 定义类型（string, int, date, enum, array, struct）, so that 数据类型系统覆盖常见业务场景
32. As a 业务建模者, I want 为 Property 定义自定义校验规则（正则、范围、枚举值）, so that 字段约束在定义层统一管理

### Interface Registry（接口契约复用）

33. As a 业务建模者, I want 创建一个 Interface 并指定它要求实现哪些 Property, so that 多个 ObjectType 可以遵守同一套契约
34. As a 业务建模者, I want 查看哪些 ObjectType 声明实现了某个 Interface, so that 我能了解契约的采用面
35. As a 业务建模者, I want 系统自动校验声明实现某 Interface 的 ObjectType 是否缺失必需 Property, so that 接口契约不会名存实亡
36. As a 业务建模者, I want Interface 支持继承另一个 Interface, so that 我可以构建分层的契约体系

### 跨模块能力

37. As a API 调用者, I want 通过 RESTful API 查询所有 ObjectType/LinkType/ActionType 的定义, so that 外部系统可以消费元数据
38. As a API 调用者, I want 通过 API 执行 CRUD 操作（创建/更新/删除类型定义）, so that 建模工作可以自动化或通过 CI 流水线完成
39. As a 系统管理员, I want 整个 Ontology 定义支持版本快照, so that 可以回滚到历史版本或做 diff 对比
40. As a 业务建模者, I want 在图谱画布中搜索任意类型名称, so that 快速跳转到目标节点

## Implementation Decisions

### 架构分层

整个系统分为两层：

**基础设施层（Property Registry + Interface Registry）**
- Property Registry 是原子字段定义存储，Property 被 ObjectType/LinkType/ActionType 共享引用
- Interface Registry 是 Property 组合的定义存储，Interface 只能被 ObjectType 实现
- 两者均提供 CRUD API，Property 的修改采用引用计数 + 影响面提示策略

**类型管理层（ObjectType Manager + LinkType Manager + ActionType Manager）**
- 三者在业务语义上平级、在存储上隔离
- 各自管理自己的类型定义，但通过 Property Registry 和 Interface Registry 共享字段定义
- LinkType 必须引用源和目标 ObjectType，ActionType 可选择绑定到 ObjectType 或 LinkType

**图编辑层（Ontology Manager）**
- 统一画布展示所有类型的可视化视图
- ObjectType 渲染为节点，LinkType 为有向边，ActionType 为可附着在节点上的标记节点
- 画布操作通过事件总线通知下游（undo/redo、脏标记、校验触发）

### 数据模型要点

- Property：全局唯一标识、数据类型枚举、校验规则集、引用计数
- Interface：全局唯一标识、必需 Property 列表、继承父 Interface、校验状态
- ObjectType：全局唯一标识、Property 绑定列表（包含本地覆盖约束）、实现 Interface 列表、主键定义
- LinkType：全局唯一标识、源 ObjectType ID、目标 ObjectType ID、基数约束、附加 Property 列表、反向名称、语义标记
- ActionType：全局唯一标识、绑定目标类型和 ID、参数定义列表（均为 Property 引用）、前置条件、副作用描述、权限要求

### 技术选型建议

- 后端语言和框架：待定（推荐 Go + 支持图查询的关系型 DB，或 Python + FastAPI + Neo4j/PostgreSQL）
- 前端画布：待定（推荐 React + xyflow/react-flow 或 cytoscape.js）
- API 风格：RESTful，JSON Schema 描述类型定义
- 存储：关系型主存储（PostgreSQL）+ 可选的图数据库加速关系遍历查询

## Testing Decisions

### 测试原则

- 只测试外部行为和对外接口，不测试内部实现细节
- 每个模块的公开 API 都需要单元测试覆盖
- 跨模块的集成测试聚焦类型引用的完整链路

### 需测试的模块

所有 6 个模块均需要测试：Property Registry、Interface Registry、ObjectType Manager、LinkType Manager、ActionType Manager、Ontology Manager API（图谱查询/CRUD）

### 测试类型

- **Property Registry 测试**：创建/更新/删除 Property、重复标识符拒绝、数据类型校验、引用计数查询
- **Interface Registry 测试**：创建/更新/删除 Interface、Property 必需列表校验、继承链校验、引用查询
- **ObjectType Manager 测试**：创建/更新/删除 ObjectType、Property 绑定/解绑、Interface 实现声明、Interface 契约校验（缺失 Property 时拒绝）
- **LinkType Manager 测试**：创建/更新/删除 LinkType、源/目标 ObjectType 存在性校验、基数约束校验、反向名称唯一性
- **ActionType Manager 测试**：创建/更新/删除 ActionType、绑定目标校验、参数定义合法性、前置条件格式校验
- **Ontology Manager 测试**：图谱查询（含过滤）、跨类型校验（如删除被 LinkType 引用的 ObjectType 时的级联处理）、导入/导出完整性
- **集成测试**：完整链路——创建 Property → 创建 Interface → 创建 ObjectType（引用 Property + 实现 Interface）→ 创建 LinkType（连接两个 ObjectType）→ 创建 ActionType（绑定到 ObjectType）→ 图谱查询无遗漏

## Out of Scope

- 实际数据存储层（数据写入、查询引擎）—— Ontology 层只管理元数据，不参与数据面
- 运行时动作执行引擎（Action 的实际执行）—— 本服务只定义 ActionType 元数据
- 实时数据同步到数据源（connector/sync）
- 多租户和 RBAC（后续迭代）
- 前端可视化 UI（本 PRD 聚焦后端 API 和语义模型设计；前端画布见后续前端专项 PRD）
- 版本 diff 和回滚（当前期仅做快照存储，不做 diff 展示）

## Further Notes

- 本 PRD 采取 **后端优先、API 先行** 策略：先实现完整的 Ontology API 和语义校验，前端画布局于后续阶段
- Property 和 Interface 的"引用-修改-影响面"是核心设计难题，需要尽早确定引用语义（强引用 vs 快照拷贝）
- LinkType 的基数约束（1:1, 1:N, N:M）在元数据层定义，实际执行层的基数校验不在本服务范围内
- ActionType 的副作用描述采用声明式 DSL 而非硬编码——建议后续单独设计 DSL 语法
