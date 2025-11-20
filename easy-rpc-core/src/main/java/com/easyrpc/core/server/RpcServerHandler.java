package com.easyrpc.core.server;

import com.easyrpc.common.proto.RpcProto;
import com.easyrpc.core.registry.LocalServiceRegistry;
import com.easyrpc.core.serialize.JavaSerializer;
import com.easyrpc.core.serialize.Serializer;
import com.easyrpc.transport.protocol.MessageType;
import com.easyrpc.transport.protocol.RpcMessage;
import com.easyrpc.transport.serialize.SerializationType;
import com.easyrpc.core.metrics.MetricsServer;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelHandler;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.MDC;

import java.lang.reflect.Method;

@ChannelHandler.Sharable
public class RpcServerHandler extends SimpleChannelInboundHandler<RpcMessage> {
    private final LocalServiceRegistry registry; private final Serializer serializer=new JavaSerializer();
    public RpcServerHandler(LocalServiceRegistry registry){ this.registry=registry; }
    @Override protected void channelRead0(ChannelHandlerContext ctx, RpcMessage msg) throws Exception {
        RpcProto.RpcRequest req=RpcProto.RpcRequest.parseFrom(msg.payload());
        if(!req.getTraceId().isEmpty()) MDC.put("traceId", req.getTraceId());
        Object impl=registry.lookup(req.getService());
        RpcProto.RpcResponse.Builder rb=RpcProto.RpcResponse.newBuilder();
        long start=System.currentTimeMillis(); MetricsServer.requests.labels(req.getService(), req.getMethod(), "provider").inc();
        if(impl==null){ rb.setSuccess(false).setErrorMessage("service not found").setErrorType("NotFound"); MetricsServer.errors.labels(req.getService(), req.getMethod(), "provider").inc(); }
        else{
            Class<?> clazz=impl.getClass(); ClassLoader cl=clazz.getClassLoader();
            Class<?>[] ptypes=new Class<?>[req.getParamTypesCount()];
            Object[] args=new Object[req.getArgsCount()];
            for(int i=0;i<ptypes.length;i++){ ptypes[i]=Class.forName(req.getParamTypes(i),false,cl); String sval=req.getArgs(i); args[i]=sval; }
            Method m=clazz.getMethod(req.getMethod(), ptypes);
            Object result=m.invoke(impl, args);
            rb.setSuccess(true).setData(String.valueOf(result));
        }
        RpcMessage resp=new RpcMessage(SerializationType.PROTOBUF, MessageType.RESPONSE, msg.requestId(), rb.build().toByteArray());
        ctx.writeAndFlush(resp);
        double ms=(System.currentTimeMillis()-start); MetricsServer.latency.labels(req.getService(), req.getMethod(), "provider").observe(ms);
        MDC.remove("traceId");
    }
    @Override public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause){
        org.slf4j.LoggerFactory.getLogger(RpcServerHandler.class).error("rpc server handler error", cause);
        ctx.close();
    }
}