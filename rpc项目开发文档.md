RPC 框架项目开发文档
文档概述
1. 文档目的
本文档为 RPC 框架（命名为：EasyRPC）的全量开发指南，涵盖项目架构、技术选型、功能实现、集成使用、兼容性保障等核心内容，用于指导开发团队规范化实现，同时为使用者提供清晰的集成与配置参考。
2. 核心目标
实现跨进程服务调用像本地调用一样简单，屏蔽网络通信、序列化、服务发现等底层细节；
支持 JDK 8/11/17/21 多版本兼容；
支持 Nacos/ZooKeeper/Etcd 多注册中心切换；
兼顾高性能、高可靠性、易用性与可扩展性；
提供生产级必备的容错、监控、诊断能力。
3. 适用范围
开发团队：用于框架开发、迭代、维护；
使用者：用于项目集成、配置、问题排查；
测试团队：用于功能测试、兼容性测试、性能测试。
一、项目基础信息
1. 技术栈选型
模块分类	技术选型	选型说明
基础环境	JDK 8（编译基准），兼容 JDK 11/17/21	采用 JDK 8 语法编写，避免高版本专有特性，通过兼容性测试保障多版本支持
构建工具	Maven 3.6+	统一依赖管理、打包构建，支持多模块拆分
网络通信	Netty 4.1.x	高性能 NIO 框架，封装 TCP 粘包 / 拆包、连接管理，支持高并发
序列化	Protobuf 3.x（默认）、Jackson 2.x（JSON）、Kryo 5.x	Protobuf：高性能、跨语言；Jackson：可读性强；Kryo：Java 专属高性能
动态代理	JDK 动态代理（默认）、CGLIB 3.x	JDK 代理适配接口，CGLIB 适配类代理，覆盖全场景
注册中心	Nacos 2.x、ZooKeeper 3.6.x、Etcd 3.x	多注册中心可配置切换，满足不同部署场景
负载均衡	自定义核心策略（随机、轮询、一致性哈希）+ SPI 扩展	轻量无依赖，支持自定义扩展
容错机制	自定义重试 / 熔断（核心）、可选集成 Sentinel 1.8.x	核心逻辑自研，生产级场景可对接成熟组件
配置管理	SnakeYAML（YAML 解析）、Properties	支持 YAML/Properties 配置，注解优先级高于配置文件
日志	SLF4J 1.7.x + Logback 1.2.x	日志门面 + 实现，解耦日志框架，支持用户灵活替换
监控	Prometheus Client 0.16.x（指标暴露）	支持对接 Prometheus+Grafana 可视化
链路追踪	SkyWalking Agent（无侵入集成）、Zipkin Brave（可选）	支持分布式链路追踪，便于跨服务问题排查
测试工具	JUnit 4.x、Mockito 3.x、JMeter 5.x	单元测试、Mock 测试、性能测试保障
2. 项目模块拆分
采用多模块架构，职责单一，便于维护与扩展：
plaintext
easy-rpc/
├── easy-rpc-core          # 核心模块：协议定义、序列化、代理、负载均衡、容错
├── easy-rpc-common        # 公共模块：工具类、常量、异常体系、通用模型
├── easy-rpc-transport     # 传输模块：Netty客户端/服务端、连接管理、消息编解码
├── easy-rpc-registry      # 注册中心模块：多注册中心适配（Nacos/ZK/Etcd）
├── easy-rpc-config        # 配置模块：配置加载、解析、热更新
├── easy-rpc-monitor       # 监控模块：指标采集、日志、链路追踪
├── easy-rpc-spring-boot-starter # SpringBoot Starter：自动装配、注解支持
└── easy-rpc-example       # 示例模块：服务端/客户端示例、功能演示
3. 兼容性说明
3.1 JDK 版本兼容
编译基准：JDK 8（源码采用 Java 8 语法，不使用 Lambda、Stream 等特性的高版本限制用法）；
兼容版本：JDK 8、11、17、21（通过maven-compiler-plugin指定source=8、target=8，并在各版本 JDK 下完成测试）；
注意事项：避免使用sun.misc包下的类（JDK 9 + 已移除），优先使用 JDK 标准 API；Kryo 序列化在 JDK 17 + 需开启--add-opens参数（详见集成文档）。
3.2 第三方组件版本兼容
组件	支持版本范围	备注
Nacos	2.0.x ~ 2.3.x	需开启 Nacos 服务发现功能
ZooKeeper	3.6.x ~ 3.8.x	支持临时节点（服务健康检查）
Etcd	3.4.x ~ 3.5.x	基于 gRPC 协议通信
SpringBoot	2.3.x ~ 3.2.x	Starter 模块适配 SpringBoot 自动装配
Netty	4.1.80.Final+	避免低版本安全漏洞
二、核心架构设计
1. 整体架构图
plaintext
┌─────────────────────────────────────────────────────────────┐
│                      客户端（Consumer）                      │
├─────────────┬─────────────┬─────────────┬─────────────┬─────┤
│  服务代理   │ 序列化/反序 │ 负载均衡    │ 容错机制    │ 监控│
│  （Proxy）  │ 列（Serialize） │ （LoadBalance） │ （FaultTolerance）│     │
├─────────────┴─────────────┴─────────────┴─────────────┴─────┤
│  配置模块（Config）  │  注册中心客户端（Registry Client）    │
├─────────────────────┬─────────────────────────────────────┬─┤
│  Netty客户端        │             本地缓存                │ │
│  （Transport Client）│  （Service Address Cache）          │ │
└─────────────────────┴─────────────────────────────────────┴─┘
           ▲                              ▲
           │                              │
           ▼                              ▼
┌─────────────────────┐        ┌─────────────────────────────┐
│  网络传输（TCP）    │        │        注册中心（Registry）  │
└─────────────────────┘        ├─────────────────────────────┤
           ▲                    │ Nacos/ZooKeeper/Etcd 适配   │
           │                    └─────────────────────────────┘
           ▼
┌─────────────────────────────────────────────────────────────┐
│                      服务端（Provider）                      │
├─────────────┬─────────────┬─────────────┬─────────────┬─────┤
│  服务暴露   │ 序列化/反序 │ 请求处理    │ 容错机制    │ 监控│
│  （Exporter）│ 列（Serialize） │ （Processor） │ （FaultTolerance）│     │
├─────────────┴─────────────┴─────────────┴─────────────┴─────┤
│  配置模块（Config）  │  注册中心客户端（Registry Client）    │
├─────────────────────┬─────────────────────────────────────┬─┤
│  Netty服务端        │             服务注册                │ │
│  （Transport Server）│  （Service Registration）           │ │
└─────────────────────┴─────────────────────────────────────┴─┘
2. 核心流程
2.1 服务启动流程
服务端启动：
加载配置（注册中心类型、端口、序列化方式等）；
扫描@RpcService注解标记的接口，初始化服务实例；
启动 Netty 服务端，监听指定端口；
向注册中心注册服务元数据（服务名、IP、端口、版本、序列化方式）；
注册中心维护服务实例列表，启动健康检查。
客户端启动：
加载配置（注册中心地址、目标服务名、超时时间等）；
扫描@RpcReference注解标记的接口，生成动态代理对象；
从注册中心订阅目标服务的实例地址列表，缓存到本地；
初始化 Netty 客户端连接池，预建立长连接。
2.2 服务调用流程（同步调用）
plaintext
客户端调用接口方法 → 代理对象拦截请求 → 封装请求对象（接口名、方法名、参数等）
→ 序列化请求对象为二进制 → 负载均衡选择服务实例 → Netty客户端发送请求
→ 服务端Netty接收请求 → 解码（解决粘包/拆包）→ 反序列化请求对象
→ 反射调用本地服务实现 → 封装响应结果（返回值/异常）→ 序列化响应
→ Netty服务端返回响应 → 客户端接收响应 → 反序列化响应 → 返回结果给调用方
3. 核心协议设计
为解决 TCP 粘包 / 拆包问题，定义统一的消息协议格式（字节序：大端序）：
字段	字节数	说明
魔数（Magic）	4	固定值0x12345678，用于校验消息合法性
消息长度	4	后续所有字段（序列化方式 + 消息类型 + 请求 ID + 数据体）的总字节数
序列化方式	1	0=Protobuf，1=Jackson，2=Kryo（支持扩展）
消息类型	1	0 = 请求消息，1 = 响应消息，2 = 心跳消息
请求 ID	8	全局唯一 ID，用于关联请求与响应（异步调用 / 重试场景）
数据体	N	序列化后的请求对象（接口名、方法名、参数等）或响应对象（返回值 / 异常）
三、详细功能实现
1. 核心模块实现
1.1 服务代理模块（easy-rpc-core）
代理方式：
JDK 动态代理：默认实现，基于InvocationHandler拦截接口方法调用；
CGLIB 代理：可选扩展，基于MethodInterceptor拦截类方法调用（需引入 CGLIB 依赖）。
核心逻辑：
java
运行
// JDK动态代理示例
public class RpcProxy implements InvocationHandler {
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        // 1. 封装请求对象
        RpcRequest request = RpcRequest.builder()
                .serviceName(method.getDeclaringClass().getName())
                .methodName(method.getName())
                .parameterTypes(method.getParameterTypes())
                .parameters(args)
                .requestId(UUID.randomUUID().toString())
                .build();
        // 2. 序列化请求
        byte[] requestBytes = SerializationFactory.getSerializer().serialize(request);
        // 3. 负载均衡选择服务实例
        ServiceInstance instance = loadBalancer.select(serviceName);
        // 4. 网络传输发送请求
        byte[] responseBytes = transportClient.send(instance.getIp(), instance.getPort(), requestBytes);
        // 5. 反序列化响应
        RpcResponse response = SerializationFactory.getSerializer().deserialize(responseBytes, RpcResponse.class);
        // 6. 处理响应（返回结果/抛出异常）
        if (response.isSuccess()) {
            return response.getData();
        } else {
            throw new RpcException(response.getErrorMessage());
        }
    }
}
注解支持：
@RpcService：服务端注解，标记需要暴露的服务接口（支持version属性指定服务版本）；
@RpcReference：客户端注解，标记需要引用的远程服务（支持registry、serializer、timeout等属性配置）。
1.2 网络传输模块（easy-rpc-transport）
基于 Netty 实现：
服务端：RpcServer，初始化NioEventLoopGroup（主从线程模型），配置ChannelPipeline（粘包拆包解码器、序列化编码器 / 解码器、业务处理器）；
客户端：RpcClient，基于连接池管理长连接，支持断线重连（通过ChannelFutureListener监听连接状态）。
粘包 / 拆包处理：
使用 Netty 的LengthFieldBasedFrameDecoder，配置如下：
java
运行
// 解码器配置（服务端/客户端通用）
pipeline.addLast(new LengthFieldBasedFrameDecoder(
        Integer.MAX_VALUE,  // 最大帧长度
        4,                  // 消息长度字段偏移量（魔数4字节后）
        4,                  // 消息长度字段占4字节
        -8,                 // 长度调整值（减去魔数+长度字段的8字节）
        0                   // 跳过的初始字节数
));
心跳机制：
客户端定期发送心跳消息（消息类型 = 2），服务端未收到心跳超过阈值则关闭连接；服务端定期检测连接状态，剔除无效连接。
1.3 序列化模块（easy-rpc-core）
SPI 扩展机制：定义Serializer接口，通过 Java SPI 加载实现类：
java
运行
public interface Serializer {
    byte[] serialize(Object obj);
    <T> T deserialize(byte[] bytes, Class<T> clazz);
    byte getType(); // 序列化方式标识（对应协议中的“序列化方式”字段）
}
实现类：
ProtobufSerializer：默认实现，基于 Protobuf 生成的 Java 类序列化；
JacksonSerializer：JSON 序列化，可读性强，适合调试；
KryoSerializer：Java 专属高性能序列化，需注意线程安全（每个线程一个 Kryo 实例）。
1.4 注册中心模块（easy-rpc-registry）
SPI 扩展机制：定义Registry接口，适配不同注册中心：
java
运行
public interface Registry {
    void register(ServiceMetadata metadata); // 服务注册
    List<ServiceInstance> discover(String serviceName); // 服务发现
    void subscribe(String serviceName, RegistryListener listener); // 订阅服务变更
    void close(); // 关闭连接
}
实现类：
NacosRegistry：基于 Nacos 的服务注册与发现，支持临时实例（健康检查）；
ZookeeperRegistry：基于 ZooKeeper 的临时节点注册服务，通过 Watcher 监听服务变更；
EtcdRegistry：基于 Etcd 的 KV 存储注册服务，通过 Watch 监听服务变更。
1.5 负载均衡模块（easy-rpc-core）
SPI 扩展机制：定义LoadBalancer接口，支持多种策略：
java
运行
public interface LoadBalancer {
    ServiceInstance select(List<ServiceInstance> instances);
}
实现类：
RandomLoadBalancer：随机选择（默认，简单高效）；
RoundRobinLoadBalancer：轮询选择（均匀分发请求）；
ConsistentHashLoadBalancer：一致性哈希（解决会话粘滞，减少缓存失效）；
WeightedRoundRobinLoadBalancer：加权轮询（按实例性能配置权重）。
1.6 容错机制模块（easy-rpc-core）
超时重试：
客户端配置timeout（默认 3 秒）和retryCount（默认 2 次）；
仅对非业务异常（网络异常、超时异常、服务不可用）触发重试；
幂等性接口通过@RpcIdempotent注解标记，支持重试；非幂等接口不重试。
熔断降级：
基于 “失败率” 触发熔断（默认失败率 50%，最小调用数 10）；
熔断状态：闭合（正常调用）→ 半开（允许部分请求试探）→ 开放（拒绝调用，返回降级结果）；
降级逻辑通过@RpcFallback注解指定（需实现目标接口）。
限流控制：
基于滑动窗口算法实现 QPS 限流；
支持全局限流和接口级限流，配置limitQps参数；
限流后返回RpcLimitException或执行降级逻辑。
2. 配置模块实现（easy-rpc-config）
配置来源（优先级从高到低）：
注解配置（@RpcReference、@RpcService的属性）；
YAML 配置文件（easy-rpc.yaml）；
Properties 配置文件（easy-rpc.properties）；
默认配置（框架内置默认值）。
核心配置项：
配置项	说明	默认值
rpc.registry.type	注册中心类型（nacos/zookeeper/etcd）	nacos
rpc.registry.address	注册中心地址（多个用逗号分隔）	127.0.0.1:8848
rpc.serializer.type	序列化方式（protobuf/jackson/kryo）	protobuf
rpc.transport.timeout	调用超时时间（毫秒）	3000
rpc.fault.retry.count	重试次数	2
rpc.loadbalancer.type	负载均衡策略（random/roundRobin/consistentHash）	random
rpc.server.port	服务端监听端口	8080
配置加载逻辑：
java
运行
public class ConfigLoader {
    public static RpcConfig load() {
        // 1. 加载默认配置
        RpcConfig config = loadDefaultConfig();
        // 2. 加载Properties配置，覆盖默认值
        loadPropertiesConfig(config);
        // 3. 加载YAML配置，覆盖Properties配置
        loadYamlConfig(config);
        // 4. 注解配置在服务暴露/引用时动态覆盖
        return config;
    }
}
3. 监控与日志模块（easy-rpc-monitor）
日志实现：
基于 SLF4J+Logback，定义统一的日志命名空间（com.easyrpc）；
关键流程日志（服务注册、请求发送、响应接收、异常）打印INFO级别；
调试日志（序列化细节、网络传输细节）打印DEBUG级别。
监控指标：
核心指标：调用量（QPS）、成功率、响应时间（P50/P90/P99）、异常类型分布；
指标采集：通过PrometheusMeterRegistry暴露/actuator/prometheus接口；
指标标签：serviceName（服务名）、methodName（方法名）、instance（实例 IP: 端口）。
链路追踪：
集成 SkyWalking：通过skywalking-agent.jar无侵入式采集链路数据；
链路上下文透传：将TraceId、SpanId存入请求头，跨服务调用时保持一致。
4. SpringBoot Starter 实现（easy-rpc-spring-boot-starter）
自动装配：
服务端：RpcProviderAutoConfiguration，扫描@RpcService注解，自动注册服务；
客户端：RpcConsumerAutoConfiguration，扫描@RpcReference注解，自动生成代理对象；
配置绑定：
通过@ConfigurationProperties(prefix = "easy-rpc")绑定配置文件中的属性；
启用注解：
提供@EnableEasyRpc注解，简化 SpringBoot 项目集成（只需在启动类添加该注解）。
四、项目集成与使用
1. 环境准备
JDK：8/11/17/21（推荐 JDK 8，兼容性最好）；
注册中心：Nacos 2.x/ZooKeeper 3.6.x/Etcd 3.x（需提前启动）；
构建工具：Maven 3.6+。
2. 服务端集成步骤
2.1 引入依赖
xml
<!-- SpringBoot项目引入Starter -->
<dependency>
    <groupId>com.easyrpc</groupId>
    <artifactId>easy-rpc-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- 注册中心依赖（按需引入，以Nacos为例） -->
<dependency>
    <groupId>com.easyrpc</groupId>
    <artifactId>easy-rpc-registry-nacos</artifactId>
    <version>1.0.0</version>
</dependency>
2.2 配置文件（application.yaml）
yaml
easy-rpc:
  registry:
    type: nacos
    address: 127.0.0.1:8848
  serializer:
    type: protobuf
  server:
    port: 8080
  fault:
    retry:
      count: 2
2.3 暴露服务
java
运行
// 1. 定义服务接口
public interface HelloService {
    String sayHello(String name);
}

// 2. 实现服务接口（添加@RpcService注解）
@RpcService(version = "1.0")
@Component
public class HelloServiceImpl implements HelloService {
    @Override
    public String sayHello(String name) {
        return "Hello, " + name + "!";
    }
}

// 3. 启动类添加@EnableEasyRpc注解
@SpringBootApplication
@EnableEasyRpc
public class ProviderApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProviderApplication.class, args);
    }
}
3. 客户端集成步骤
3.1 引入依赖
xml
<!-- 同服务端依赖 -->
<dependency>
    <groupId>com.easyrpc</groupId>
    <artifactId>easy-rpc-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
<dependency>
    <groupId>com.easyrpc</groupId>
    <artifactId>easy-rpc-registry-nacos</artifactId>
    <version>1.0.0</version>
</dependency>
3.2 配置文件（application.yaml）
yaml
easy-rpc:
  registry:
    type: nacos
    address: 127.0.0.1:8848
  serializer:
    type: protobuf
  transport:
    timeout: 3000
  loadbalancer:
    type: roundRobin
3.3 调用远程服务
java
运行
// 1. 引入服务接口（与服务端一致）
public interface HelloService {
    String sayHello(String name);
}

// 2. 客户端引用服务（添加@RpcReference注解）
@RestController
public class HelloController {
    @RpcReference(version = "1.0", fallback = HelloServiceFallback.class)
    private HelloService helloService;

    @GetMapping("/hello")
    public String hello(String name) {
        return helloService.sayHello(name);
    }
}

// 3. 降级实现类（可选）
public class HelloServiceFallback implements HelloService {
    @Override
    public String sayHello(String name) {
        return "Hello, " + name + "! (fallback)";
    }
}

// 4. 启动类添加@EnableEasyRpc注解
@SpringBootApplication
@EnableEasyRpc
public class ConsumerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConsumerApplication.class, args);
    }
}
4. 非 SpringBoot 项目集成
4.1 服务端示例
java
运行
public class ProviderMain {
    public static void main(String[] args) {
        // 1. 加载配置
        RpcConfig config = RpcConfig.builder()
                .registryType("nacos")
                .registryAddress("127.0.0.1:8848")
                .serializerType("protobuf")
                .serverPort(8080)
                .build();

        // 2. 初始化RPC服务端
        RpcServer rpcServer = new RpcServer(config);

        // 3. 注册服务
        rpcServer.registerService(HelloService.class, new HelloServiceImpl(), "1.0");

        // 4. 启动服务端
        rpcServer.start();
    }
}
4.2 客户端示例
java
运行
public class ConsumerMain {
    public static void main(String[] args) {
        // 1. 加载配置
        RpcConfig config = RpcConfig.builder()
                .registryType("nacos")
                .registryAddress("127.0.0.1:8848")
                .serializerType("protobuf")
                .timeout(3000)
                .build();

        // 2. 初始化RPC客户端
        RpcClient rpcClient = new RpcClient(config);

        // 3. 获取代理对象
        HelloService helloService = rpcClient.getProxy(HelloService.class, "1.0");

        // 4. 调用远程服务
        String result = helloService.sayHello("EasyRPC");
        System.out.println(result); // 输出：Hello, EasyRPC!
    }
}
五、测试与兼容性保障
1. 测试策略
1.1 单元测试
覆盖核心组件：序列化 / 反序列化、负载均衡、协议编解码、配置加载；
框架：JUnit 4.x + Mockito；
要求：核心组件单元测试覆盖率≥80%。
1.2 集成测试
测试场景：服务注册 / 发现、跨进程调用、容错机制（重试 / 熔断）、注册中心切换；
环境：本地搭建 Nacos/ZooKeeper/Etcd 集群，模拟分布式环境；
要求：所有集成场景测试用例 100% 通过。
1.3 兼容性测试
JDK 版本测试：在 JDK 8/11/17/21 环境下执行所有测试用例；
第三方组件版本测试：验证不同版本注册中心（如 Nacos 2.0.x/2.3.x）的兼容性；
要求：无兼容性报错，核心功能正常。
1.4 性能测试
测试工具：JMeter 5.x；
测试指标：QPS、响应时间（P50/P90/P99）、并发连接数；
基准：单服务实例支持 QPS≥10000，P99 响应时间≤50ms。
2. JDK 兼容性保障措施
编码规范：
源码采用 Java 8 语法，避免使用var、sealed等高版本特性；
避免使用sun.misc、com.sun等非标准 API，优先使用java.util、java.lang标准包；
序列化组件选择兼容多 JDK 版本的实现（如 Protobuf、Jackson）。
编译配置：
xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.8.1</version>
    <configuration>
        <source>8</source>
        <target>8</target>
        <encoding>UTF-8</encoding>
        <compilerArguments>
            <bootclasspath>${java.home}/lib/rt.jar</bootclasspath>
        </compilerArguments>
    </configuration>
</plugin>
特殊处理：
JDK 9 + 模块系统：在module-info.java中声明依赖导出（如需）；
JDK 17 + 反射限制：Kryo 序列化需开启--add-opens java.base/java.lang=ALL-UNNAMED。
六、部署与运维
1. 部署架构
服务端：多实例部署，通过注册中心实现负载均衡；
注册中心：
Nacos：推荐集群部署（至少 3 节点），支持 AP/CP 切换；
ZooKeeper：集群部署（至少 3 节点），保证高可用；
Etcd：集群部署（至少 3 节点），基于 Raft 协议保证一致性。
网络要求：客户端、服务端、注册中心之间网络互通（默认端口：Netty 服务端 8080，Nacos 8848，ZooKeeper 2181，Etcd 2379）。
2. 运维监控
日志收集：通过 ELK 栈（Elasticsearch+Logstash+Kibana）收集框架日志，便于问题排查；
指标监控：Prometheus+Grafana 部署，导入 EasyRPC 预设监控面板，监控 QPS、响应时间、异常率；
链路追踪：SkyWalking/Zipkin 部署，追踪跨服务调用链路，定位慢调用、异常调用。
3. 常见问题排查
问题现象	可能原因	排查方案
服务注册失败	注册中心未启动 / 地址配置错误	检查注册中心状态，验证配置文件中registry.address
客户端找不到服务实例	服务端未注册 / 注册中心未同步	查看注册中心控制台，确认服务实例是否存在
序列化 / 反序列化报错	JDK 版本不兼容 / 序列化方式不匹配	统一客户端与服务端序列化方式，检查 JDK 版本
调用超时	网络延迟 / 服务端处理慢 / 并发过高	查看服务端日志，排查慢接口，增加服务实例
熔断触发	服务端异常率过高	排查服务端异常原因，修复后熔断自动恢复
七、版本迭代计划
版本	核心功能	发布时间（预计）
v1.0.0	基础核心功能（代理、序列化、Netty 传输、多注册中心、负载均衡、重试）	2025-12
v1.1.0	容错增强（熔断降级、限流）、监控指标、SpringBoot Starter 优化	2026-02
v1.2.0	跨语言支持（Go/PHP 客户端）、加密传输、压缩传输	2026-04
v2.0.0	性能优化（连接池升级、序列化优化）、分布式事务支持	2026-06
八、附录
1. 核心异常体系
异常类	说明
RpcException	框架根异常
RpcConnectionException	连接异常（如服务端不可达、断线）
RpcTimeoutException	调用超时异常
RpcSerializationException	序列化 / 反序列化异常
RpcRegistryException	注册中心异常（如注册失败、发现失败）
RpcLimitException	限流异常
RpcFallbackException	降级执行异常
2. 扩展开发指南
2.1 自定义序列化器
实现Serializer接口；
在META-INF/services目录下创建com.easyrpc.serialize.Serializer文件，写入自定义实现类全路径；
配置文件中指定rpc.serializer.type为自定义序列化器的getType()返回值。
2.2 自定义负载均衡策略
实现LoadBalancer接口；
在META-INF/services目录下创建com.easyrpc.loadbalance.LoadBalancer文件，写入自定义实现类全路径；
配置文件中指定rpc.loadbalancer.type为自定义策略名称。
3. 联系方式
开发团队：easy-rpc-dev@xxx.com
文档版本：v1.0
最后更新时间：2025-11-20
