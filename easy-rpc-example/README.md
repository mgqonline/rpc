# easy-rpc-example

## 模块职责
- 提供端到端示例：服务端、客户端与注册中心联调。

## 运行步骤
- 构建：`mvn -DskipTests package`
- 设置注册中心地址（可选）：`export EASY_RPC_REGISTRY_ADDR=127.0.0.1:8848`
- 启动服务端：
  - `java -cp target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.ServerMain`
- 启动客户端：
  - `java -cp target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.ClientMain`

## 期望输出
- 控制台打印：`Hello, RPC`
- 失败时触发降级：`Fallback Hello, RPC`

## 指标
- 访问 `http://localhost:9090/metrics` 查看 Prometheus 指标。

## 多实例与粘滞路由演示
- 启动多实例服务端：
  - `java -cp target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.ServerMultiMain`
- 方式一（注册中心）：在 `application.yml` 设置 `easy.rpc.registry-address: 127.0.0.1:8848`，`load-balancer: consistentHash`
- 方式二（静态端点，不依赖注册中心）：在 `application.yml` 设置 `easy.rpc.static-endpoints: 127.0.0.1:8088,127.0.0.1:8089`，`registry-address: ""`，`load-balancer: consistentHash`
- 启动 Spring Boot 消费者：
  - `java -cp target/easy-rpc-example-1.0.0-SNAPSHOT-jar-with-dependencies.jar com.easyrpc.example.consumer.ConsumerApplication`
- 观察日志：`RpcClientProxy` 打印选用实例，`userA` 重复调用应粘滞到同一实例，`userB` 可能落到另一实例。