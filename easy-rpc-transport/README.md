# easy-rpc-transport

## 模块职责
- 基于 Netty 的客户端/服务端网络传输层。
- 提供粘包/拆包、编解码、连接管理与发送能力。

## 关键类
- `NettyServer`：服务端，支持注入 `ChannelInboundHandler` 处理业务。
- `NettyClient`：客户端，管理连接与请求发送，支持 `connectIfNecessary(host,port)`。

## 协议要点
- 自定义帧格式，配合 `LengthFieldBasedFrameDecoder` 处理消息边界。

## 使用方法
- 服务端：在 `core` 模块内通过 `RpcServer` 封装使用。
- 客户端：由 `RpcClientProxy` 调用 `NettyClient.send(...)` 发送消息。