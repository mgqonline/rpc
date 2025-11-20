package com.easyrpc.transport.codec;

import com.easyrpc.transport.protocol.RpcMessage;
import io.netty.buffer.ByteBuf; 
import io.netty.channel.ChannelHandlerContext; 
import io.netty.handler.codec.MessageToByteEncoder;

public class RpcMessageEncoder extends MessageToByteEncoder<RpcMessage>{
    @Override protected void encode(ChannelHandlerContext ctx,RpcMessage msg,ByteBuf out){
        byte[] payload=msg.payload(); int headerExtra=1+1+8; int length=headerExtra+payload.length;
        out.writeInt(RpcMessage.MAGIC); out.writeInt(length); out.writeByte(msg.serializationType());
        out.writeByte(msg.messageType()); out.writeLong(msg.requestId()); out.writeBytes(payload);
    }
}