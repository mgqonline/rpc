# JDK 17/21 迁移与使用指南

## 概述
- 目标：将当前基于 JDK 8 的工程迁移到 JDK 17 或 JDK 21，并保证各模块构建、运行、联调正常。
- 范围：父工程与所有子模块（common/transport/core/registry/starter/example）。

## 编译配置
- 父工程统一编译参数
  - 在父 `pom.xml` 维护编译版本（`maven.compiler.source/target`），并确保编译插件对所有子模块生效（pom.xml:57、pom.xml:72）
  - 切换到 JDK 17：将 `maven.compiler.source`、`maven.compiler.target` 改为 `17`
  - 切换到 JDK 21：将 `maven.compiler.source`、`maven.compiler.target` 改为 `21`
- 构建顺序
  - 先执行 `mvn -DskipTests -pl easy-rpc-common -am clean package` 以重新生成 `RpcProto` 并编译为新的字节码版本
  - 再执行根目录 `mvn -DskipTests clean package`，避免跨模块字节码版本不一致（例如 52→61 版本差异）

## 运行时参数（JDK 9+ 模块化反射）
- Netty 与部分底层 I/O 在高版本 JDK 上可能触发强封装限制，建议在运行时添加以下 JVM 选项：
  - `--add-opens java.base/sun.nio.ch=ALL-UNNAMED`
  - `--add-opens java.base/java.nio=ALL-UNNAMED`
- 使用示例（服务端/消费者）：
  - `java --add-opens java.base/sun.nio.ch=ALL-UNNAMED --add-opens java.base/java.nio=ALL-UNNAMED -cp ... com.easyrpc.example.ServerMain`

## 依赖兼容性建议
- Netty：`4.1.111.Final` 可在 JDK 17/21 运行；如遇反射访问告警，按上文添加 `--add-opens`
- Protobuf：`3.25.x` 在 JDK 17/21 兼容；`protobuf-maven-plugin` 使用独立 `protoc` 不受 JDK 限制
- SLF4J/Logback：当前 `slf4j 1.7.x` + `logback 1.2.x` 在 JDK 17 可用；在 JDK 21 建议升级到：
  - `slf4j 2.0.x`
  - `logback 1.4.x`
- Spring Boot：示例使用 `2.7.18`（支持 JDK 8–17）。若运行在 JDK 21，建议升级到 `3.2.x`（需 JDK 17+，并注意 Jakarta 迁移影响）。

## Spring Boot 升级策略
- 若选择 JDK 17：可继续使用 `spring-boot 2.7.18` 或升级到 `3.2.x`
- 若选择 JDK 21：建议升级到 `spring-boot 3.2.x`
  - 检查并迁移依赖中的 `javax.*` 到 `jakarta.*`（当前工程未直接使用 Servlet/EE API，迁移影响较小）
  - 保持 Starter 注解与配置（`@EnableEasyRpc`、`@ConfigurationProperties`）不变

## 模块级变更清单
- parent（根工程）
  - 更新 `pom.xml` 编译参数为目标 JDK 版本，确认编译插件已在 `build/plugins` 中启用（pom.xml:72）
- easy-rpc-common
  - 无代码变更；重新运行 Protobuf 生成与编译，确保输出字节码版本与目标 JDK 一致
- easy-rpc-transport
  - 无代码变更；如运行时出现反射封装异常，按“运行时参数”添加 `--add-opens`
- easy-rpc-core
  - 无代码变更；容错与负载均衡逻辑不依赖特定 JDK API
- easy-rpc-registry
  - 无代码变更；Nacos 2.3.x 兼容 JDK 17/21；未来接入 ZK/Etcd 时选择对应客户端版本（见下文）
- easy-rpc-spring-boot-starter
  - 若升级到 Boot 3.2.x：仅需更新依赖版本；当前代码不使用 `javax.*`，无需 Jakarta 迁移
- easy-rpc-example
  - 运行命令可加入 `--add-opens` 参数；如升级到 Boot 3.2.x，示例依赖版本一并调整

## 注册中心版本建议
- Nacos：推荐 `2.3.x`（示例已适配）
- ZooKeeper：推荐 `3.8.x`（计划适配）
- Etcd：推荐 `3.5.x`（计划适配）

## 验证步骤
- JDK 切换后执行：
  - `mvn -DskipTests -pl easy-rpc-common -am clean package`
  - `mvn -DskipTests clean package`
- 直连模式：
  - 服务端：`java --add-opens ... -cp easy-rpc-example/target/... com.easyrpc.example.ServerMain`
  - 消费者：`java --add-opens ... -Deasy.rpc.registry-address= -cp easy-rpc-example/target/... com.easyrpc.example.consumer.ConsumerApplication`
- 注册中心模式：
  - 启动 Nacos（2.3.x）并设置地址
  - 服务端注册：`java --add-opens ... -Deasy.rpc.registry-address=127.0.0.1:8848 -cp easy-rpc-example/target/... com.easyrpc.example.ServerMultiMain`
  - 消费者订阅：`java --add-opens ... -cp easy-rpc-example/target/... com.easyrpc.example.consumer.ConsumerApplication`

## 常见问题与处理
- 类文件版本不一致（`major 52/61`）：
  - 原因：不同模块用不同 JDK 编译或增量构建遗留旧产物
  - 处理：先重构建 `easy-rpc-common`，再全量 `clean package`
- 模块化反射异常：
  - 处理：按“运行时参数”添加 `--add-opens`
- Spring Boot 在 JDK 21 报版本不兼容：
  - 处理：升级到 Boot `3.2.x`，并更新 SLF4J/Logback 到兼容版本