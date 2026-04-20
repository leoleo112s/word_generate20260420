# 智能文档生成系统

基于 [poi-tl](https://github.com/Sayi/poi-tl) 构建的 Word 文档生成微服务，配合本地部署的 **Dify** 完成意图识别与流程编排，支持用户通过 Web 管理页面自助配置文档模板与数据来源，无需改代码。

---

## 系统架构

```
用户输入
  └─► Dify（意图识别 + 流程编排）
            │
            │ POST /api/generate
            ▼
      本系统（文档生成服务）
       ├── 根据 intentKey 匹配模板
       ├── 调用业务 REST API 拉取数据
       ├── JSONPath 提取字段值
       └── poi-tl 渲染 → .docx 文件
```

---

## 快速启动

**环境要求**：Java 17+、Maven 3.8+

```bash
# 克隆并启动
git clone <本仓库>
cd word_generate20260420
mvn spring-boot:run

# 访问管理页面
open http://localhost:8080
```

H2 控制台（开发调试）：http://localhost:8080/h2-console

---

## 功能模块

### Web 管理页面

| 页面 | 地址 | 功能 |
|---|---|---|
| 模板列表 | `/templates` | 查看、新建、删除文档模板 |
| 模板配置 | `/templates/{id}/edit` | 上传 .docx、配置意图关键词、配置字段映射 |
| API 连接 | `/api-configs` | 管理业务系统 REST API 连接、测试连通性 |

### REST API（供 Dify 调用）

**生成文档**
```http
POST /api/generate
Content-Type: application/json

{
  "intentKey": "purchase_order",
  "params": {
    "orderId": "ORD-2024-001",
    "userId": "U123"
  }
}
```

响应：
```json
{
  "success": true,
  "downloadUrl": "http://localhost:8080/api/files/采购订单_20240101120000_abc12345.docx",
  "fileName": "采购订单_20240101120000_abc12345.docx"
}
```

**下载文档**
```http
GET /api/files/{fileName}
```

**模板 CRUD**
```
GET    /api/templates
POST   /api/templates         (multipart: name, intentKeywords, file, description)
PUT    /api/templates/{id}
DELETE /api/templates/{id}
GET    /api/templates/{id}/fields       # 解析模板中的 {{变量}} 列表
```

**字段映射**
```
GET    /api/templates/{id}/mappings
POST   /api/templates/{id}/mappings
PUT    /api/templates/mappings/{id}
DELETE /api/templates/mappings/{id}
```

**API 连接配置**
```
GET    /api/api-configs
POST   /api/api-configs
PUT    /api/api-configs/{id}
DELETE /api/api-configs/{id}
POST   /api/api-configs/{id}/test       # 测试连通性
```

---

## 使用流程

### 1. 制作 Word 模板

在 Word 中用 `{{变量名}}` 标记动态字段，保存为 `.docx`：

```
尊敬的 {{customerName}}，

您的订单 {{orderId}} 已于 {{orderDate}} 确认。
订单金额：{{totalAmount}} 元
```

poi-tl 支持的标签类型：

| 语法 | 类型 | 说明 |
|---|---|---|
| `{{name}}` | 文本 | 普通文本替换 |
| `{{@image}}` | 图片 | 图片插入 |
| `{{#list}}` | 列表 | 有序/无序列表 |
| `{{?condition}}` | 条件 | 条件块（不满足则隐藏） |

### 2. 上传模板并配置意图关键词

进入 **模板配置页面**，上传 `.docx` 文件，填写意图关键词（逗号分隔），例如：

```
purchase_order,采购单,采购订单
```

Dify 传入的 `intentKey` 与此处任一关键词匹配时，即使用该模板。

### 3. 配置业务 API 连接

进入 **API 连接页面**，填写业务系统的接口地址和认证信息。

支持认证方式：无认证 / Bearer Token / Basic Auth。

### 4. 配置字段映射

在模板配置页面的 **字段映射** 区域，为每个 `{{变量}}` 配置数据来源：

| 配置项 | 说明 | 示例 |
|---|---|---|
| API 连接 | 选择调用哪个业务接口 | 订单查询接口 |
| 查询参数 | 传给 API 的参数（支持 `${paramName}` 占位符） | `{"id":"${orderId}"}` |
| JSONPath | 从响应 JSON 中提取字段值 | `$.data.customerName` |
| 静态值 | 不调用 API，直接使用固定文本 | `内部文件` |
| 默认值 | API 返回为空时使用 | `--` |

### 5. 在 Dify 中配置 HTTP 调用

在 Dify 工作流中添加 **HTTP Request 节点**：

- Method：`POST`
- URL：`http://your-server:8080/api/generate`
- Body：
  ```json
  {
    "intentKey": "{{意图识别节点的输出}}",
    "params": {
      "orderId": "{{用户输入的订单ID}}"
    }
  }
  ```

---

## 配置说明

`src/main/resources/application.yml`

```yaml
server:
  port: 8080

app:
  upload-dir: ./uploads          # 模板文件存储目录
  output-dir: ./output           # 生成文档输出目录
  download-base-url: http://localhost:8080  # 文档下载地址前缀（部署到公网时修改）

spring:
  datasource:
    url: jdbc:h2:file:./data/wordgen  # 切换 MySQL 时替换此行
```

**切换 MySQL**：取消 `pom.xml` 中 MySQL 依赖的注释，修改 `application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/wordgen?useUnicode=true&characterEncoding=utf8
    username: root
    password: yourpassword
    driver-class-name: com.mysql.cj.jdbc.Driver
```

---

## 项目结构

```
src/main/java/com/example/wordgen/
├── WordGenerateApplication.java       # 启动类
├── controller/
│   ├── DocumentController.java        # 文档生成 & 下载接口
│   ├── TemplateController.java        # 模板 & 字段映射接口
│   └── ApiConfigController.java       # API 连接配置接口
├── service/
│   ├── DocumentService.java           # 主流程：意图匹配 → 数据拉取 → 渲染
│   ├── DataFetchService.java          # 调用业务 REST API
│   ├── DataTransformService.java      # JSONPath 提取 + 参数替换
│   ├── DocumentRenderService.java     # 封装 poi-tl 渲染逻辑
│   └── TemplateService.java           # 模板文件 & 字段映射管理
├── entity/
│   ├── DocumentTemplate.java
│   ├── TemplateFieldMapping.java
│   └── ApiConfig.java
└── web/
    └── WebController.java             # Web 管理页面路由
```

---

## 技术栈

| 组件 | 版本 | 用途 |
|---|---|---|
| Spring Boot | 3.2.5 | 应用框架 |
| poi-tl | 1.12.2 | Word 文档模板引擎 |
| H2 Database | 内嵌 | 开发数据库 |
| Thymeleaf | 3.x | Web 管理页面 |
| JSONPath | 2.9.0 | API 响应数据提取 |
| Bootstrap | 5.3 | 管理页面 UI |
