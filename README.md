# EasyRPC 使用说明

## 模块概览
- `easy-rpc-common`：公共模型与 Protobuf 协议
- `easy-rpc-transport`：Netty 客户端/服务端传输层
- `easy-rpc-core`：客户端代理、容错（重试/熔断/限流/降级）、服务端处理、指标
- `easy-rpc-registry`：注册中心接口与适配（当前 Nacos）
- `easy-rpc-spring-boot-starter`：Spring Boot 自动装配与配置绑定
- `easy-rpc-example`：端到端示例（非 Spring 与 Spring Boot 消费者）

## 启动优先级
- 1) 可选：启动注册中心（Nacos）并配置地址
- 2) 构建工程：`mvn -DskipTests clean package`
- 3) 启动示例服务端：`ServerMain`（自动注册实例，暴露指标）
- 4) 启动消费者：
  - Spring Boot 消费者：`ConsumerApplication`（推荐）
  - 非 Spring 客户端：`ClientMain`（直连或订阅）
- 5) 验证输出与指标

## 快速开始（直连模式）
- 构建：`mvn -DskipTests package`
- 启动服务端：
  - `java -cp easy-rpc-example/target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.ServerMain`
- 启动 Spring Boot 消费者（关闭注册中心配置）：
  - `java -Deasy.rpc.registry-address= -cp easy-rpc-example/target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.consumer.ConsumerApplication`
- 期望输出：`Hello, RPC`
- 指标：`http://localhost:9090/metrics`

## 快速开始（Nacos 注册中心）
- 启动 Nacos（默认端口 `8848`）
- 配置地址（二选一）：
  - Spring Boot：在 `easy-rpc-example/src/main/resources/application.yml` 设置 `easy.rpc.registry-address: 127.0.0.1:8848`
  - 环境变量：`export EASY_RPC_REGISTRY_ADDR=127.0.0.1:8848`
- 启动服务端（自动注册）：
  - `java -cp easy-rpc-example/target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.ServerMain`
- 启动消费者（自动订阅并负载均衡选择实例）：
  - `java -cp easy-rpc-example/target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.consumer.ConsumerApplication`

## 注册中心演示（版本与操作）
- Nacos（已适配）
  - 推荐版本：`2.3.x`
  - 启动：`sh startup.sh -m standalone`（或 Docker：`docker run -d -p 8848:8848 -e MODE=standalone nacos/nacos-server:2.3.2`）
  - 地址配置：`easy.rpc.registry-address: 127.0.0.1:8848`
  - 说明：当前代码已内置 Nacos 适配器（`NacosRegistry`），服务端启动后自动注册，消费者订阅并负载均衡选择实例
- ZooKeeper（计划适配）
  - 推荐版本：`3.8.x`
  - 启动：`docker run -d --name zookeeper -p 2181:2181 zookeeper:3.8`（或本地 `bin/zkServer.sh start`）
  - 地址约定：`127.0.0.1:2181`
  - 说明：需引入 ZooKeeper 适配器并实现 `Registry`（如 `ZookeeperRegistry`），消费者与服务端通过统一 `Registry` SPI 接入；演示命令与 Nacos 类似，替换为 ZooKeeper 地址
- Etcd（计划适配）
  - 推荐版本：`3.5.x`
  - 启动：`docker run -d --name etcd -p 2379:2379 -p 2380:2380 quay.io/coreos/etcd:v3.5`，客户端端点：`http://127.0.0.1:2379`
  - 地址约定：`127.0.0.1:2379`
  - 说明：需引入 Etcd 适配器并实现 `Registry`（如 `EtcdRegistry`），服务注册/发现与订阅通过统一接口；演示方式与 Nacos 类似，替换为 Etcd 地址

提示：当前项目的演示注册中心为 Nacos。ZK/Etcd 适配可通过实现 `com.easyrpc.registry.Registry` 接口快速接入，Starter 中可扩展配置项以选择注册中心类型。

## 多实例与负载均衡演示
- 启动多实例服务端：
  - `java -cp easy-rpc-example/target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.ServerMultiMain`
- 两种消费者配置方式：
  - 注册中心：`easy.rpc.registry-address: 127.0.0.1:8848`，`easy.rpc.load-balancer: consistentHash`
  - 静态端点：`easy.rpc.registry-address: ""`，`easy.rpc.static-endpoints: 127.0.0.1:8088,127.0.0.1:8089`，`easy.rpc.load-balancer: consistentHash`
- 启动消费者后观察日志：
  - `RpcClientProxy` 打印选用实例；相同首参数（如 `userA`）应粘滞到同一实例，多次调用保持稳定。

## 配置项
- Spring Boot（`application.yml` → `easy.rpc.*`）：
  - `registry-address`：注册中心地址（为空则直连 `127.0.0.1:8088`）
  - `load-balancer`：`random` / `roundRobin` / `consistentHash`
  - `rate-qps`：限流阈值
  - `retry-count`、`retry-backoff-ms`：重试次数与退避
  - `breaker-min-calls`、`breaker-fail-rate`、`breaker-open-ms`：熔断阈值与开放时长
- 环境变量（非 Spring 或覆盖）：
  - `EASY_RPC_RATE_QPS`
  - `EASY_RPC_RETRY_COUNT`, `EASY_RPC_RETRY_BACKOFF_MS`
  - `EASY_RPC_BREAKER_MIN_CALLS`, `EASY_RPC_BREAKER_FAIL_RATE`, `EASY_RPC_BREAKER_OPEN_MS`

## 注解与自动装配
- `@EnableEasyRpc`：启用框架自动装配（Starter 提供）
- `@RpcReference(interfaceClass=YourService.class)`：注入远程代理
- `@RpcFallback(YourFallback.class)`：指定降级类（需实现目标接口）

## 目录内文档
- `easy-rpc-common/README.md`：协议与模型
- `easy-rpc-transport/README.md`：传输层说明
- `easy-rpc-core/README.md`：代理/容错/负载均衡/服务端处理/指标
- `easy-rpc-registry/README.md`：注册中心适配
- `easy-rpc-spring-boot-starter/README.md`：自动装配与配置绑定
- `easy-rpc-example/README.md`：示例运行说明

## 关键文件索引
- 客户端代理入口：`easy-rpc-core/src/main/java/com/easyrpc/core/client/RpcClientProxy.java:21`
- 客户端实例选择与连接：`easy-rpc-core/src/main/java/com/easyrpc/core/client/RpcClientProxy.java:32`
- 服务端请求处理：`easy-rpc-core/src/main/java/com/easyrpc/core/server/RpcServerHandler.java:16`
- 负载均衡（轮询）：`easy-rpc-core/src/main/java/com/easyrpc/core/lb/RoundRobinLoadBalancer.java:1`
- Starter 自动装配：`easy-rpc-spring-boot-starter/src/main/java/com/easyrpc/starter/EasyRpcAutoConfiguration.java:13`
- Nacos 注册：`easy-rpc-core/src/main/java/com/easyrpc/core/server/RpcServer.java:23`
- Protobuf 协议：`easy-rpc-common/src/main/proto/rpc.proto:4`、`easy-rpc-common/src/main/proto/rpc.proto:12`

## 常见问题
- IDE 未识别生成源：执行 Maven Reimport；如仍有问题，标记 `easy-rpc-common/target/generated-sources/protobuf/java` 为 Sources 根目录
- JDK/语言级别：统一为 JDK 8，父工程 `maven-compiler-plugin` 已设置 `1.8`
- 直连失败：确认本地服务端端口 `8088` 已启动；或改用注册中心模式