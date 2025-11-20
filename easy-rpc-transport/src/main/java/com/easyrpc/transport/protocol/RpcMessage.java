package com.easyrpc.transport.protocol;

import com.easyrpc.transport.serialize.SerializationType;

public final class RpcMessage {
    public static final int MAGIC=0xCAFEBABE;
    private final byte serializationType; 
    private final byte messageType; 
    private final long requestId; 
    private final byte[] payload;
    public RpcMessage(SerializationType st, MessageType mt, long requestId, byte[] payload){
        this.serializationType=st.code(); this.messageType=mt.code(); this.requestId=requestId; this.payload=payload==null?new byte[0]:payload;
    }
    public byte serializationType(){return serializationType;} 
    public byte messageType(){return messageType;}
    public long requestId(){return requestId;} 
    public byte[] payload(){return payload;}
}