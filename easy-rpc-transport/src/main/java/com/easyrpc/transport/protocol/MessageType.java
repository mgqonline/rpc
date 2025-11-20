package com.easyrpc.transport.protocol;

public enum MessageType {
    REQUEST((byte)1), RESPONSE((byte)2), HEARTBEAT((byte)3), HANDSHAKE((byte)4);
    private final byte code; 
    MessageType(byte code){this.code=code;} 
    public byte code(){return code;}
}