# 智能文档生成系统

基于 [poi-tl](https://github.com/Sayi/poi-tl) 构建的 Word 文档生成微服务，配合本地部署的 **Dify** 完成意图识别与数据编排。

**职责分工：**
- **Dify**：意图识别、数据采集与处理、将所有字段值传入本系统
- **本系统**：根据意图匹配模板，使用传入数据直接渲染 `.docx` 文档

---

## 系统架构

```
用户输入
  └─► Dify（意图识别 + 数据采集 + 字段组装）
            │
            │ POST /api/generate
            │ { "intentKey": "purchase_order", "data": { "customerName": "张三", ... } }
            ▼
      本系统（文档生成服务）
       ├── 根据 intentKey 匹配模板
       └── poi-tl 渲染 → .docx 文件
```

---

## 快速启动

**环境要求**：Java 17+、Maven 3.8+

```bash
git clone <本仓库>
cd word_generate20260420
mvn spring-boot:run

# 访问管理页面
open http://localhost:8080
```

H2 控制台（开发调试）：http://localhost:8080/h2-console

---

## REST API

### 生成文档（供 Dify 调用）

```http
POST /api/generate
Content-Type: application/json

{
  "intentKey": "purchase_order",
  "data": {
    "customerName": "张三",
    "orderId": "ORD-2024-001",
    "orderDate": "2024-01-01",
    "totalAmount": "5000"
  }
}
```

> `data` 的 key 必须与模板中的 `{{变量名}}` 完全一致，由 Dify 负责保证。

响应：
```json
{
  "success": true,
  "downloadUrl": "http://localhost:8080/api/files/采购订单_20240101120000_abc12345.docx",
  "fileName": "采购订单_20240101120000_abc12345.docx"
}
```

### 下载文档

```http
GET /api/files/{fileName}
```

### 模板管理

```
GET    /api/templates                  # 模板列表
POST   /api/templates                  # 新建（multipart: name, intentKeywords, file, description）
PUT    /api/templates/{id}             # 更新
DELETE /api/templates/{id}             # 删除
GET    /api/templates/{id}/fields      # 解析 .docx 中的 {{变量名}} 列表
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

| 语法 | 类型 |
|---|---|
| `{{name}}` | 文本替换 |
| `{{@image}}` | 图片插入 |
| `{{#list}}` | 列表 |
| `{{?condition}}` | 条件块 |

### 2. 上传模板并配置意图关键词

进入 **Web 管理页面** → 新建模板，上传 `.docx`，填写意图关键词（逗号分隔）：

```
purchase_order,采购单,采购订单
```

Dify 传入的 `intentKey` 与此处任一关键词匹配时使用该模板。

上传后页面会自动解析并展示模板中的所有 `{{变量名}}`，可直接复制用于配置 Dify 的输出字段。

### 3. 在 Dify 中配置 HTTP 调用

在 Dify 工作流末尾添加 **HTTP Request 节点**：

- Method：`POST`
- URL：`http://your-server:8080/api/generate`
- Body：
  ```json
  {
    "intentKey": "{{意图识别节点输出}}",
    "data": {
      "customerName": "{{变量1}}",
      "orderId": "{{变量2}}"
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
  download-base-url: http://localhost:8080  # 部署到公网时修改此地址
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
│   └── TemplateController.java        # 模板管理接口
├── service/
│   ├── DocumentService.java           # 意图匹配 → poi-tl 渲染
│   ├── DocumentRenderService.java     # 封装 poi-tl，解析模板变量
│   └── TemplateService.java           # 模板文件管理
├── entity/
│   └── DocumentTemplate.java
└── web/
    └── WebController.java             # Web 管理页面路由
```

---

## 技术栈

| 组件 | 版本 |
|---|---|
| Spring Boot | 3.2.5 |
| poi-tl | 1.12.2 |
| H2 Database | 内嵌 |
| Thymeleaf + Bootstrap 5 | Web 管理页面 |
