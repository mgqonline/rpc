package com.easyrpc.example.provider;

import com.easyrpc.core.annotation.RpcService;
import com.easyrpc.example.api.GreetingService;

@RpcService(interfaceClass = GreetingService.class)
public class GreetingServiceImpl implements GreetingService {
    @Override public String hello(String name){ return "Hello, "+name; }
}