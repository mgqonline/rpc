package com.easyrpc.transport.serialize;

public enum SerializationType {
    PROTOBUF((byte)1), JSON((byte)2), KRYO((byte)3);
    private final byte code; 
    SerializationType(byte code){this.code=code;} 
    public byte code(){return code;}
}