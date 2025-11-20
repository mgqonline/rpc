package com.easyrpc.example.provider;

import com.easyrpc.example.api.GreetingService;

public class GreetingServiceFallback implements GreetingService {
    @Override public String hello(String name){ return "Fallback Hello, "+name; }
}