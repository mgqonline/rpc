package com.easyrpc.example.api;

import java.io.Serializable;

public interface GreetingService extends Serializable { 
    String hello(String name); 
}