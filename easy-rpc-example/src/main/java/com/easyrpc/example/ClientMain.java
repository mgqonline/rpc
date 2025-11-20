package com.easyrpc.example;

import com.easyrpc.core.client.RpcClientProxy;
import com.easyrpc.core.registry.CachedServiceDirectory;
import com.easyrpc.core.registry.ServiceDiscovery;
import com.easyrpc.core.lb.RandomLoadBalancer;
import com.easyrpc.example.api.GreetingService;
import com.easyrpc.example.provider.GreetingServiceFallback;
import com.easyrpc.registry.nacos.NacosRegistry;
import com.easyrpc.transport.NettyClient;

public class ClientMain {
    public static void main(String[] args) throws Exception {
        NettyClient c=new NettyClient();
        String addr=System.getenv().getOrDefault("EASY_RPC_REGISTRY_ADDR", "");
        RpcClientProxy proxy;
        if(!addr.isEmpty()){
            NacosRegistry reg=new NacosRegistry(addr);
            CachedServiceDirectory dir=new CachedServiceDirectory(reg); dir.subscribe(GreetingService.class.getName());
            ServiceDiscovery sd=new ServiceDiscovery(dir, new RandomLoadBalancer());
            proxy=new RpcClientProxy(c, GreetingService.class, 3000, sd, GreetingServiceFallback.class);
        }else{
            c.connect("127.0.0.1",8088);
            proxy=new RpcClientProxy(c, GreetingService.class, 3000);
        }
        GreetingService svc=proxy.create(GreetingService.class);
        System.out.println(svc.hello("RPC")); c.close();
    }
}