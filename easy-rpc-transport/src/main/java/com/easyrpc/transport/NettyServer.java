package com.easyrpc.transport;

import com.easyrpc.transport.codec.RpcMessageDecoder;
import com.easyrpc.transport.codec.RpcMessageEncoder;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.timeout.IdleStateHandler;

public class NettyServer {
    private final int port;
    private final ChannelInboundHandler handler;
    private EventLoopGroup boss; private EventLoopGroup worker; private Channel serverChannel;
    public NettyServer(int port, ChannelInboundHandler handler){ this.port=port; this.handler=handler; }
    public void start() throws InterruptedException{
        boss=new NioEventLoopGroup(1); worker=new NioEventLoopGroup();
        ServerBootstrap b=new ServerBootstrap().group(boss,worker).channel(NioServerSocketChannel.class)
            .childHandler(new ChannelInitializer<Channel>(){
                @Override protected void initChannel(Channel ch){
                    ChannelPipeline p=ch.pipeline();
                    p.addLast(new IdleStateHandler(0,0,60));
                    p.addLast(new LengthFieldBasedFrameDecoder(Integer.MAX_VALUE,4,4,0,0));
                    p.addLast(new RpcMessageDecoder()); p.addLast(new RpcMessageEncoder());
                    p.addLast(handler);
                }
            }).childOption(ChannelOption.TCP_NODELAY,true).childOption(ChannelOption.SO_KEEPALIVE,true);
        serverChannel=b.bind(port).sync().channel();
    }
    public void stop(){ if(serverChannel!=null)serverChannel.close(); if(worker!=null)worker.shutdownGracefully(); if(boss!=null)boss.shutdownGracefully(); }
    public int port(){ return port; }
}