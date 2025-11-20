package com.easyrpc.transport.codec;

import com.easyrpc.transport.protocol.MessageType; 
import com.easyrpc.transport.protocol.RpcMessage; 
import com.easyrpc.transport.serialize.SerializationType;
import io.netty.buffer.ByteBuf; 
import io.netty.channel.ChannelHandlerContext; 
import io.netty.handler.codec.ByteToMessageDecoder;
import java.util.List;

public class RpcMessageDecoder extends ByteToMessageDecoder{
    @Override protected void decode(ChannelHandlerContext ctx,ByteBuf in,List<Object> out){
        if(in.readableBytes()<8)return; in.markReaderIndex(); int magic=in.readInt(); int length=in.readInt();
        if(magic!=RpcMessage.MAGIC||in.readableBytes()<length){in.resetReaderIndex(); return;}
        byte st=in.readByte(); byte mt=in.readByte(); long rid=in.readLong();
        int payloadLen=length-(1+1+8); byte[] payload=new byte[payloadLen]; if(payloadLen>0)in.readBytes(payload);
        out.add(new RpcMessage(resolveSt(st),resolveMt(mt),rid,payload));
    }
    private SerializationType resolveSt(byte c){ if(c==SerializationType.PROTOBUF.code())return SerializationType.PROTOBUF;
        if(c==SerializationType.JSON.code())return SerializationType.JSON; if(c==SerializationType.KRYO.code())return SerializationType.KRYO; return SerializationType.PROTOBUF; }
    private MessageType resolveMt(byte c){ if(c==MessageType.REQUEST.code())return MessageType.REQUEST;
        if(c==MessageType.RESPONSE.code())return MessageType.RESPONSE; if(c==MessageType.HEARTBEAT.code())return MessageType.HEARTBEAT;
        if(c==MessageType.HANDSHAKE.code())return MessageType.HANDSHAKE; return MessageType.REQUEST; }
}