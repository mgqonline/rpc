package com.easyrpc.core.serialize;

public interface Serializer {
    byte[] serialize(Object obj);
    Object deserialize(byte[] bytes, Class<?> type);
}