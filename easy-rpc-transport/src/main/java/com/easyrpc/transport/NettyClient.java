package com.easyrpc.transport;

import com.easyrpc.common.proto.RpcProto;
import com.easyrpc.transport.codec.RpcMessageDecoder;
import com.easyrpc.transport.codec.RpcMessageEncoder;
import com.easyrpc.transport.protocol.MessageType;
import com.easyrpc.transport.protocol.RpcMessage;
import com.easyrpc.transport.serialize.SerializationType;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.timeout.IdleStateHandler;
import java.net.InetSocketAddress;
import java.util.concurrent.*;

public class NettyClient {
    private final EventLoopGroup group=new NioEventLoopGroup(); private Channel channel;
    private String currentHost; private int currentPort;
    private final ConcurrentHashMap<Long, CompletableFuture<RpcProto.RpcResponse>> futures=new ConcurrentHashMap<>();
    public void connect(String host,int port) throws InterruptedException{
        Bootstrap b=new Bootstrap().group(group).channel(NioSocketChannel.class).option(ChannelOption.TCP_NODELAY,true)
            .handler(new ChannelInitializer<Channel>(){
                @Override protected void initChannel(Channel ch){
                    ChannelPipeline p=ch.pipeline();
                    p.addLast(new IdleStateHandler(0,0,30));
                    p.addLast(new LengthFieldBasedFrameDecoder(Integer.MAX_VALUE,4,4,0,0));
                    p.addLast(new RpcMessageDecoder()); p.addLast(new RpcMessageEncoder());
                    p.addLast(new SimpleChannelInboundHandler<RpcMessage>(){
                        @Override protected void channelRead0(ChannelHandlerContext ctx,RpcMessage msg) throws Exception{
                            RpcProto.RpcResponse resp=RpcProto.RpcResponse.parseFrom(msg.payload());
                            CompletableFuture<RpcProto.RpcResponse> f=futures.remove(msg.requestId());
                            if(f!=null)f.complete(resp);
                        }
                        @Override public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause){
                            for(CompletableFuture<RpcProto.RpcResponse> f: futures.values()){ f.completeExceptionally(cause); }
                            futures.clear();
                            ctx.close();
                        }
                        @Override public void channelInactive(ChannelHandlerContext ctx) throws Exception {
                            super.channelInactive(ctx);
                        }
                    });
                }
            });
        channel=b.connect(new InetSocketAddress(host,port)).sync().channel();
        currentHost=host; currentPort=port;
    }
    public void connectIfNecessary(String host, int port) throws InterruptedException {
        if(channel==null || currentPort!=port || (currentHost==null || !currentHost.equals(host))){
            if(channel!=null) channel.close();
            connect(host, port);
        }
    }
    public CompletableFuture<RpcProto.RpcResponse> send(long requestId, RpcProto.RpcRequest req){
        if(channel==null || !channel.isActive()){
            try{ if(currentHost!=null) connect(currentHost, currentPort); }catch(InterruptedException ignored){}
        }
        CompletableFuture<RpcProto.RpcResponse> f=new CompletableFuture<>();
        futures.put(requestId,f);
        RpcMessage m=new RpcMessage(SerializationType.PROTOBUF, MessageType.REQUEST, requestId, req.toByteArray());
        channel.writeAndFlush(m);
        return f;
    }
    public void close(){ if(channel!=null)channel.close(); group.shutdownGracefully(); }
}