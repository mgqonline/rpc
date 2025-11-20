package com.easyrpc.example;

import com.easyrpc.core.server.RpcServer;
import com.easyrpc.core.metrics.MetricsServer;
import com.easyrpc.example.provider.GreetingServiceImpl;

public class ServerMain {
    public static void main(String[] args) throws Exception {
        MetricsServer.start(9090);
        RpcServer s=new RpcServer(8088); s.register(new GreetingServiceImpl()); s.start();
    }
}