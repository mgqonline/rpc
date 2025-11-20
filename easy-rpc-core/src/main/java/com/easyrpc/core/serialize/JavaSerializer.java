package com.easyrpc.core.serialize;

import java.io.*;

public class JavaSerializer implements Serializer{
    @Override public byte[] serialize(Object obj){
        try(ByteArrayOutputStream bos=new ByteArrayOutputStream(); ObjectOutputStream oos=new ObjectOutputStream(bos)){
            oos.writeObject(obj); oos.flush(); return bos.toByteArray();
        }catch(Exception e){throw new RuntimeException(e);} 
    }
    @Override public Object deserialize(byte[] bytes, Class<?> type){
        try(ByteArrayInputStream bis=new ByteArrayInputStream(bytes); ObjectInputStream ois=new ObjectInputStream(bis)){
            Object o=ois.readObject(); return type.isInstance(o)?o:o;
        }catch(Exception e){throw new RuntimeException(e);} 
    }
}