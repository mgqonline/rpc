package com.easyrpc.common.exception;

public class RpcConnectionException extends RuntimeException {
    public RpcConnectionException(String m){super(m);} 
    public RpcConnectionException(String m,Throwable c){super(m,c);} 
}