# easy-rpc-registry

## 模块职责
- 提供注册中心接口与适配实现（当前为 Nacos）。
- 实例注册、发现与订阅变更。

## 关键类
- `registry/Registry`：注册中心 SPI 接口（register/discover/subscribe）。
- `registry/nacos/NacosRegistry`：Nacos 适配实现。

## 使用方法
- 服务端：在 `RpcServer.start()` 中读取 `EASY_RPC_REGISTRY_ADDR` 并注册实例。
- 客户端：通过 `CachedServiceDirectory` 订阅接口名，`ServiceDiscovery` 应用负载均衡选择实例。

## 部署
- 运行 Nacos（默认端口 `8848`），配置地址为 `host:port`。