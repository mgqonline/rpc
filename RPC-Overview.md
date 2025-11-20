# RPC 技术栈与原理总览（项目记录）

## 技术与版本
- 语言与构建
  - JDK：8（统一编译与运行，`pom.xml:18-19`）
  - Maven 插件：`maven-compiler-plugin 3.11.0`（`pom.xml:59-76`）、`maven-shade-plugin 3.5.1`（`easy-rpc-example/pom.xml:49-61`）
- 核心依赖
  - Netty：`4.1.111.Final`（`pom.xml:28-31`）
  - Protobuf Java：`3.25.3`（`pom.xml:33-36`）
  - SLF4J：`1.7.36`（`pom.xml:38-41`）；Logback：`1.2.13`（`pom.xml:43-46`）
  - Prometheus Simpleclient：`0.16.0`（`easy-rpc-core/pom.xml:30-39`，含 `simpleclient_httpserver`、`simpleclient_hotspot`）
  - Spring Boot：`2.7.18`（`easy-rpc-example/pom.xml:30-33`）
  - Nacos Client：`2.2.1`（`easy-rpc-registry/pom.xml:20-23`）

## 模块概览
- `easy-rpc-common`：协议定义与生成（`rpc.proto` → `RpcProto`）
- `easy-rpc-transport`：Netty 客户端/服务端与编解码
- `easy-rpc-core`：
  - 客户端代理、服务端处理器、容错（限流/重试/熔断）、负载均衡
  - 指标服务：`MetricsServer` 暴露 `/metrics` 与 JVM 指标（`easy-rpc-core/src/main/java/com/easyrpc/core/metrics/MetricsServer.java:12`）
- `easy-rpc-registry`：注册中心 SPI 与 Nacos 适配（`NacosRegistry`）
- `easy-rpc-spring-boot-starter`：自动装配入口（服务扫描/消费者代理）
- `easy-rpc-example`：直连与注册中心调用示例，日志 `traceId` 输出（`easy-rpc-example/src/main/resources/logback.xml:3`）

## RPC 工作原理
- 客户端调用拦截
  - 使用 JDK 动态代理拦截接口方法，构造 `RpcRequest`（服务名/方法名/参数/时间戳/traceId）
  - 位置：`easy-rpc-core/src/main/java/com/easyrpc/core/client/RpcClientProxy.java:36-41`
- 序列化与传输
  - Protobuf 将请求/响应消息序列化为二进制，通过 Netty TCP 通道传输
- 服务端接入与执行
  - 服务端从本地注册表查找实现，反射执行并返回 `RpcResponse`
  - 位置：`easy-rpc-core/src/main/java/com/easyrpc/core/server/RpcServer.java:12-16`
- 服务注册与发现
  - 服务端读取 `EASY_RPC_REGISTRY_ADDR` 并将接口名与实例注册到 Nacos（`RpcServer.java:17-28`）
  - 客户端通过 `CachedServiceDirectory` 订阅、`ServiceDiscovery` 选择实例（`easy-rpc-core/src/main/java/com/easyrpc/core/registry/ServiceDiscovery.java:8-10`）
  - Nacos 适配：`easy-rpc-registry/src/main/java/com/easyrpc/registry/nacos/NacosRegistry.java:15-31`
- 容错设计
  - 速率限制（`RateLimiter`）、重试（带退避）、熔断（失败率阈值）在客户端执行（`RpcClientProxy.java:30-34,40,43-51`）

## 观测性与链路追踪
- 指标
  - 自定义：`easyrpc_requests_total`、`easyrpc_errors_total`、`easyrpc_latency_ms`、`easyrpc_up`
  - JVM：通过 `simpleclient_hotspot` 自动导出 `jvm_*` 指标（在 `MetricsServer.start` 中初始化）
- 日志
  - 客户端生成 `traceId` 并写入 MDC（`RpcClientProxy.java:36`），服务端从请求中提取（`easy-rpc-core/src/main/java/com/easyrpc/core/server/RpcServerHandler.java:22`）
  - 示例日志 pattern 输出 `traceId`（`logback.xml:3`）
- 验证
  - 服务端开启监控：`easy-rpc-example/src/main/java/com/easyrpc/example/ServerMain.java:8`
  - 访问指标：`curl http://localhost:9090/metrics`

## 在项目中的运用场景
- 微服务之间的接口级调用：跨进程、跨主机透明调用（服务编排/聚合）
- 动态扩容与流量调度：通过注册中心发现实例，负载均衡自动选择最优节点
- 容错与稳定性提升：网络波动与下游故障时，限流/重试/熔断保障用户体验
- 观测性与问题定位：指标/日志/traceId 支撑性能优化与故障排查

## 为什么使用 RPC 能让项目更好
- 透明性：以接口为中心，业务代码不依赖网络细节（连接、序列化、重试策略）
- 可扩展性：横向扩展服务实例，通过注册中心与负载均衡快速扩容
- 可维护性：统一的容错、超时与重试策略，减少散落在业务代码中的网络处理逻辑
- 可观测性：统一收集接口调用指标与链路标识，便于持续优化与容量规划

## 与其它 RPC/远程调用框架的比较
- Dubbo
  - 特点：成熟的 Java RPC 框架，内置多协议（Dubbo/Triple/REST）、丰富的治理（路由、限流、熔断、降级）、强生态（与 Spring 深度集成）
  - 适用：Java 技术栈、对服务治理能力要求高、与阿里生态/Nacos/注册中心深度集成场景
- gRPC
  - 特点：Google 推出的跨语言 RPC 框架，基于 HTTP/2 与 Protobuf，支持流式、双向流，生成多语言 Stub
  - 适用：多语言系统、需要高性能与双向流的实时通信、云原生环境（K8s/Service Mesh）
- Spring Cloud OpenFeign
  - 特点：声明式 HTTP 客户端，通过注解生成接口代理，天然适配 Spring 生态
  - 适用：HTTP/REST 风格服务、对二进制编解码要求不高、使用 Spring Cloud 的微服务系统
- Motan / SOFARPC 等
  - 特点：各有协议与治理特点，贴近特定生态或公司内部最佳实践
  - 适用：已有生态绑定或历史系统延续迁移

### 本项目与它们的差异与定位
- 本项目追求轻量与可控：
  - 协议与编解码简单可读（Protobuf），便于快速问题定位
  - 以 Netty 为核心实现，扩展性好，易于定制传输层行为
  - 内建最小治理能力（限流/重试/熔断/负载均衡），避免复杂度爆炸
- 如果需要更复杂的服务治理、跨语言强需求或流式通信，分别可考虑：
  - 强治理：Dubbo
  - 跨语言与流式：gRPC
  - REST 生态：OpenFeign

## 运维与部署建议
- 运行参数
  - JDK 8 环境统一编译与运行
  - 如在 JDK 17/21 运行，建议添加：
    - `--add-opens java.base/sun.nio.ch=ALL-UNNAMED`
    - `--add-opens java.base/java.nio=ALL-UNNAMED`
- 注册中心
  - Nacos 建议使用 `2.2.x/2.3.x`，地址格式 `host:port`
- 指标与日志
  - 通过 `/metrics` 接入 Prometheus，结合 Grafana 可视化；日志中包含 `traceId` 便于串联链路

## 关键代码参考
- 服务端监控启动：`easy-rpc-example/src/main/java/com/easyrpc/example/ServerMain.java:8`
- 客户端调用与 traceId：`easy-rpc-core/src/main/java/com/easyrpc/core/client/RpcClientProxy.java:36`
- 服务端 traceId 提取：`easy-rpc-core/src/main/java/com/easyrpc/core/server/RpcServerHandler.java:22`
- 服务发现与负载均衡：`easy-rpc-core/src/main/java/com/easyrpc/core/registry/ServiceDiscovery.java:8`
- Nacos 适配：`easy-rpc-registry/src/main/java/com/easyrpc/registry/nacos/NacosRegistry.java:15`