# easy-rpc-core

## 模块职责
- 客户端代理与容错（重试、熔断、限流、降级）。
- 服务端请求处理（反射调用实现类）。
- 负载均衡与服务发现封装。
- 指标采集与暴露。

## 关键类
- `client/RpcClientProxy`：构造请求、容错控制、发现实例、发送与解析响应。
- `server/RpcServerHandler`：解析请求、反射执行、返回响应。
- `registry/CachedServiceDirectory`、`registry/ServiceDiscovery`：订阅缓存与实例选择。
- `lb/*`：`Random`、`RoundRobin`、`ConsistentHash` 等策略实现。
- `fault/*`：`CircuitBreaker`、`RetryPolicy`、`RateLimiter`。
- `metrics/MetricsServer`：Prometheus 指标。

## 配置项
- 环境变量：
  - `EASY_RPC_RATE_QPS`
  - `EASY_RPC_RETRY_COUNT`, `EASY_RPC_RETRY_BACKOFF_MS`
  - `EASY_RPC_BREAKER_MIN_CALLS`, `EASY_RPC_BREAKER_FAIL_RATE`, `EASY_RPC_BREAKER_OPEN_MS`

## 部署/操作
- 作为库被示例或 Starter 使用。
- 指标端口由示例工程启动（默认 `9090`）。