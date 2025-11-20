# easy-rpc-common

## 模块职责
- 提供公共模型与 Protobuf 协议定义。
- 为各模块共享的类型与常量的存放处。

## 关键文件
- `src/main/proto/rpc.proto`：RPC 请求/响应协议。
- `src/main/java/com/easyrpc/common/model/ServiceInstance.java`：注册中心服务实例模型。

## 构建与生成
- 使用 `protobuf-maven-plugin` 生成 Java 类，生成目录：`target/generated-sources/protobuf/java`。
- 已通过 `build-helper-maven-plugin` 将生成目录加入源码路径，IDE 需执行 Maven Reimport。

## 操作方法
- 无需独立部署，被其他模块作为依赖引用。
- 若协议更新：修改 `rpc.proto` 后执行 `mvn -pl easy-rpc-common -am package` 生成代码。