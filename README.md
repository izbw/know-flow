<div align="center">

# Know Flow

**面向企业与团队的开箱即用 RAG 知识库与智能问答平台**

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.5-42b883.svg)](https://vuejs.org/)
[![Elasticsearch](https://img.shields.io/badge/Elasticsearch-8.10-005571.svg)](https://www.elastic.co/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

[界面预览](#-界面预览) · [核心功能](#-核心功能) · [系统架构](#-系统架构) · [快速开始](#-快速开始) · [进阶配置](#-进阶配置) · [离线评测](#-离线评测与工具)

</div>

---

## 📖 项目简介

**Know Flow** 是一个基于 **RAG（检索增强生成）** 架构的企业级 AI 知识库系统，致力于将团队分散在文档、手册、故障复盘与日常记录中的非结构化资料，转化为具备权限隔离、来源可溯与高可靠异步入库能力的智能问答知识库。

系统采用前后端分离设计，支持接入 OpenAI 兼容协议的云端大模型（如 DeepSeek、通义千问）或本地部署模型（如 Ollama），并提供从文档解析、智能切分、混合检索、流式问答到离线效果评测的全流程能力。

---

## 🖼️ 界面预览

### 智能问答工作台
![Know Flow 智能问答工作台](docs/images/chat-workspace.png)

| 多租户组织权限管理 | 多模型与 Embedding 配置 |
| :---: | :---: |
| ![多租户组织标签](docs/images/org-tag.png) | ![多模型服务商配置](docs/images/model-provider.png) |

---

## ✨ 核心功能

- **📄 多格式文档管理与可靠入库**
  - 支持 PDF、Word、Excel、PPT、Markdown、TXT 等常见格式解析；PDF 支持基于 LiteParse 的页级解析，并可选接入 Tesseract 或阿里云 OCR 识别扫描件。
  - 支持大文件 **5MB 分片上传、MD5 秒传与断点续传**；通过 Outbox 事务表投递 Kafka 任务与消费端租约防重，保障大规模文档异步解析与向量化的可靠性。
- **🧠 语义切分与混合检索（Hybrid Search）**
  - 按「段落 → 句子 → HanLP 分词」逐级切分并保留上下文重叠边界，避免信息截断。
  - 支持 **BM25 全文检索 + 高维向量 KNN** 双路并行召回，经 **RRF（倒数排名融合）** 与 **Rerank 模型**（如 `gte-rerank-v2`）精排，并提供超时自动降级保护。
  - 内置 **Contextual Retrieval**（入库侧上下文补写）与 **Parent-Child**（命中子块扩展邻近父块）检索策略。
- **💬 实时流式问答与引用溯源**
  - 基于 WebSocket 提供全双工流式输出，支持对话途中随时中断生成以及弱网断线重连恢复。
  - 回答附带**原文引用编号、页码定位与片段预览**，支持开启引用事后核验（Citation Verification），标记无原文支撑的可疑陈述。
- **🔐 多租户与精细化权限隔离**
  - 提供「**私有空间 / 组织标签层级 / 公开知识库**」三级可见性模型，并基于 JWT + Spring Security 鉴权。
  - 权限校验直接下推至 Elasticsearch 查询过滤层，保证多租户下检索隔离与分页准确。
- **⚖️ 文档冲突巡检与索引平滑重建**
  - 新文档入库向量化后，自动比对已有知识库中的高相似段落，识别关键数值/版本冲突并提交管理员仲裁。
  - 切换 Embedding 模型时，支持新建版本索引后台重建、抽样探测通过后切换别名，并支持一键回滚。
- **📊 内置离线 RAG 评测与配额治理**
  - 支持分块级 `Recall@K`、`MRR` 检索评测与 `LLM-as-a-Judge` 生成评分，自动归因检索漏召回或生成偏差，并支持抽样人工复核与 Cohen's kappa 一致性校准。
  - 集成多模型 Provider 路由、故障转移、Redis 令牌桶限流与用量额度统计。

---

## 🏗️ 系统架构

```mermaid
flowchart LR
    User["Web 前端 (Vue 3)"] -->|REST / WebSocket| Gateway["Spring Boot 后端\n(JWT + 权限 + 限流)"]

    subgraph Ingest["异步入库链路"]
        Upload["分片上传\n(Redis Bitmap + MinIO)"] --> Outbox["MySQL Outbox\n+ Kafka"]
        Outbox --> Parse["文档解析与切分\n(Tika / LiteParse / HanLP)"]
        Parse -.->|可选| Ctx["Contextual Retrieval\n上下文补写"]
        Parse --> Embed["Embedding 向量化"]
        Ctx --> Embed
    end

    subgraph Storage["存储与检索引擎"]
        MySQL[("MySQL 8\n元数据 / 对话 / 冲突")]
        MinIO[("MinIO\n分片与原文件")]
        ES[("Elasticsearch 8\nBM25 + Dense Vector")]
        Redis[("Redis\n进度 / 上下文 / 限流")]
    end

    subgraph Query["检索与对话链路"]
        Search["权限前置过滤\nBM25 + KNN 双路召回"] --> RRF["RRF 融合 + Rerank 重排"]
        RRF --> Parent["父子块上下文扩展"]
        Parent --> LLM["LLM 流式生成\n(DeepSeek / Ollama)"]
        LLM -.->|可选| Verify["引用核验"]
    end

    Gateway --> Upload
    Embed --> ES
    Gateway --> Search
    LLM -->|WebSocket 流式推送| User
```

---

## 🚀 快速开始

### 前置要求

| 组件 | 版本要求 | 说明 |
| --- | --- | --- |
| **JDK** | 17+ | 后端运行与编译 |
| **Maven** | 3.8.6+ | 后端依赖与构建 |
| **Node.js / pnpm** | 18.20+ / 8.7+ | 前端构建与调试 |
| **Docker & Compose** | 最新稳定版 | 一键启动 MySQL / Redis / MinIO / Kafka / Elasticsearch |
| **LiteParse CLI** *(可选)* | `@llamaindex/liteparse` | 上传解析 PDF 文档需全局安装：`npm install -g @llamaindex/liteparse` |

### 1. 获取代码并准备配置

```bash
git clone https://github.com/izbw/know-flow.git
cd know-flow
cp .env.example .env
```

`.env.example` 的中间件端口与账密已与 `docs/docker-compose.yaml` 默认值对齐，首次运行只需补充模型密钥与管理员初始化配置：

| 变量名 | 说明 | 示例 / 默认值 |
| --- | --- | --- |
| `JWT_SECRET_KEY` | Base64 编码的 32 字节密钥（可用 `openssl rand -base64 32` 生成） | `.env.example` 已提供开发默认示例 |
| `DEEPSEEK_API_KEY` | LLM 对话模型密钥（OpenAI 兼容接口） | 必填（对话生成） |
| `EMBEDDING_API_KEY` | 向量化与重排模型 API Key | 必填（文档入库与检索） |
| `ADMIN_BOOTSTRAP_ENABLED` | 本地首次启动自动创建管理员（生产环境初始化后请改为 `false`） | 默认 `true` |
| `ADMIN_BOOTSTRAP_USERNAME` / `PASSWORD` | 默认管理员账号与密码（**长度至少 12 位**，生产环境务必修改） | `admin` / `KnowFlowAdmin2026!` |
| `APP_AUTH_REGISTRATION_MODE` | 注册模式（`INVITE_ONLY` / `OPEN` / `CLOSED`） | 默认 `INVITE_ONLY` |

### 2. 启动基础中间件

使用内置的 Docker Compose 启动 MySQL（3306）、Redis（6379）、Kafka（9092）、MinIO（API 19000 / Console 19001）与 Elasticsearch（9200）：

```bash
cd docs
docker compose up -d
cd ..
```

> 首次启动时 Elasticsearch 容器会自动安装 `analysis-ik` 中文分词插件，请等待约 30~60 秒直至各容器状态变为 `healthy`。

### 3. 启动后端服务

后端启动时会自动加载根目录 `.env`，并自动完成 MySQL 建库建表、MinIO 存储桶创建、Kafka Topic 创建、ES 索引初始化与默认组织标签初始化：

```bash
mvn spring-boot:run
```

后端默认运行在 `http://localhost:8081`。若尚未填写 `EMBEDDING_API_KEY`，后端仍可正常启动（会自动跳过示例文档导入），在管理后台配置模型 Key 后即可开始上传与问答。

### 4. 启动前端应用与首次登录

```bash
cd frontend
pnpm install
pnpm run dev
```

启动成功后访问 **`http://localhost:9527`**（开发环境已配置 Vite 代理转发至 `http://localhost:8081/api/v1`）：
- 使用默认管理员账号 **`admin`** / 密码 **`KnowFlowAdmin2026!`**（或你在 `.env` 中自定义的账号密码）直接登录；
- 系统默认处于邀请码注册模式（`INVITE_ONLY`），登录后可在后台「邀请码管理」生成邀请码给其他成员注册，或将 `.env` 中 `APP_AUTH_REGISTRATION_MODE` 改为 `OPEN` 开放自由注册。

---

## ⚙️ 进阶配置

系统在 [application.yml](src/main/resources/application.yml) 与 [.env.example](.env.example) 中提供了丰富的能力开关，无需改代码即可通过环境变量热切换：

| 功能模块 | 核心环境变量 / 配置项 | 默认值 | 说明 |
| --- | --- | --- | --- |
| **上下文检索** | `KNOWLEDGE_CONTEXTUAL_RETRIEVAL_ENABLED` | `false` | 入库时由 LLM 滑动窗口批量生成分块上下文说明 |
| **父子块扩展** | `SEARCH_PARENT_CONTEXT_ENABLED` | `true` | 命中子块后自动拼接同文档前后相邻分块（单块上限 1500 字） |
| **重排序阈值** | `SEARCH_RERANK_SCORE_THRESHOLD` | `0.1` | `gte-rerank-v2` 最低保留得分阈值，低于则过滤 |
| **引用事后校验** | `AI_CITATION_VERIFICATION_ENABLED` | `false` | 回答完成后异步核验引用陈述是否被原文片段支撑 |
| **文档冲突检测** | `KNOWLEDGE_CONFLICT_ENABLED` | `true` | 向量化完成后自动检测新旧文档关键数值/版本冲突 |
| **PDF OCR 识别** | `FILE_PARSING_LITEPARSE_OCR_ENABLED` | `false` | 开启后支持识别扫描版 PDF 内嵌文字（Tesseract / 阿里云 OCR） |

---

## 📊 离线评测与工具

项目内置了轻量级 RAG 离线评测系统（仅 `ADMIN` 角色可调用），方便在调整分块大小、检索权重或重排阈值后量化对比效果：

1. **发起评测任务**（支持内置数据集 `sample-eval.jsonl`、`medical-ops-eval-v1.jsonl` 或自定义上传 JSONL）：

```bash
curl -X POST http://localhost:8081/api/v1/admin/eval/run \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"datasetPath": "classpath:eval/medical-ops-eval-v1.jsonl", "topK": 5, "label": "baseline"}'
```

2. **多轮评测报告横向对比**：

```bash
python scripts/eval_compare.py eval-reports/report_a.json eval-reports/report_b.json
```

3. **流式断线重连冒烟测试**：

```bash
node scripts/chat-reconnect-smoke-test.mjs --username admin --password <YOUR_PASSWORD>
```

---

## 🛠️ 技术栈与项目结构

<details>
<summary>点击展开完整目录结构与技术栈清单</summary>

### 技术栈
- **后端**：Spring Boot 3.4.2、Java 17、Spring Security + JWT、Spring Data JPA、WebFlux、WebSocket
- **前端**：Vue 3、TypeScript、Vite、Naive UI、Pinia、Vue Router、UnoCSS、pnpm
- **存储与消息**：MySQL 8.0、Redis 7.x、Elasticsearch 8.10、Apache Kafka、MinIO
- **文档与 AI**：Apache Tika、LiteParse、HanLP、OpenAI 兼容 LLM / Embedding / Rerank 接口

### 目录结构

```text
know-flow/
├── src/main/java/com/knowflow/
│   ├── client/          # LLM / Embedding / Rerank 客户端及熔断限流治理
│   ├── config/          # 安全认证、ES/Kafka/MinIO/Redis 初始化配置
│   ├── consumer/        # Kafka 异步文档处理消费端与背压控制
│   ├── controller/      # REST API 控制器（上传、检索、会话、管理后台）
│   ├── handler/         # WebSocket 流式对话处理器
│   ├── model/           # JPA 实体与领域模型
│   ├── repository/      # 数据访问层
│   └── service/         # 分块、混合检索、上下文增强、引用校验、冲突检测与评测服务
├── src/main/resources/  # 配置文件、ES Mapping、评测集与限流 Lua 脚本
├── frontend/            # Vue 3 + TypeScript 前端工程
├── docs/                # Docker Compose、数据库 DDL 与工程设计文档
└── scripts/             # 评测对比脚本、冒烟测试与发布脚本
```

</details>

---

## 📄 开源协议

本项目基于 [Apache License 2.0](LICENSE) 开源协议发布。
