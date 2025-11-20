package com.easyrpc.example;

import com.easyrpc.core.server.RpcServer;
import com.easyrpc.core.metrics.MetricsServer;
import com.easyrpc.example.provider.GreetingServiceImpl;

public class ServerMultiMain {
    public static void main(String[] args) throws Exception {
        MetricsServer.start(9090);
        RpcServer s1=new RpcServer(8088); s1.register(new GreetingServiceImpl()); s1.start();
        RpcServer s2=new RpcServer(8089); s2.register(new GreetingServiceImpl()); s2.start();
    }
}