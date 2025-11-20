# easy-rpc-spring-boot-starter

## 模块职责
- Spring Boot 自动装配与配置绑定。
- 提供注解注入远程服务引用与降级类。

## 关键类与注解
- `EasyRpcAutoConfiguration`：自动装配，注入 `NettyClient` 与 `RpcClientProxy`。
- `EasyRpcProperties`：`easy.rpc.*` 配置绑定。
- `@RpcReference`：字段注入远程代理。
- `@RpcFallback`：指定降级类（需实现目标接口）。

## 配置示例（application.yml）
```yaml
easy:
  rpc:
    registry-address: 127.0.0.1:8848
    load-balancer: roundRobin
    rate-qps: 200
    retry-count: 2
    retry-backoff-ms: 200
    breaker-min-calls: 10
    breaker-fail-rate: 0.5
    breaker-open-ms: 5000
```

## 使用方法
- 在启动类上添加 `@EnableEasyRpc`。
- 在字段上标注 `@RpcReference(interfaceClass=YourService.class)`，可选 `@RpcFallback(YourFallback.class)`。