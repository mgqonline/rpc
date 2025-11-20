package com.easyrpc.common.exception;

public class RpcTimeoutException extends RuntimeException {
    public RpcTimeoutException(String m){super(m);} 
    public RpcTimeoutException(String m,Throwable c){super(m,c);} 
}