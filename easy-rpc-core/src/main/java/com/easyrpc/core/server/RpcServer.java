package com.easyrpc.core.server;

import com.easyrpc.core.annotation.RpcService;
import com.easyrpc.core.registry.LocalServiceRegistry;
import com.easyrpc.transport.NettyServer;
import com.easyrpc.common.model.ServiceInstance;
import com.easyrpc.registry.nacos.NacosRegistry;

public class RpcServer {
    private final LocalServiceRegistry registry=new LocalServiceRegistry();
    private final NettyServer server;
    private NacosRegistry nacos;
    public RpcServer(int port){ this.server=new NettyServer(port, new RpcServerHandler(registry)); }
    public void register(Object impl){
        RpcService ann=impl.getClass().getAnnotation(RpcService.class);
        if(ann!=null){ registry.register(ann.interfaceClass().getName(), impl); }
    }
    public void start() throws InterruptedException { 
        server.start(); 
        String addr=System.getenv().getOrDefault("EASY_RPC_REGISTRY_ADDR", System.getProperty("easy.rpc.registry-address", null));
        if(addr!=null && !addr.isEmpty()){
            nacos=new NacosRegistry(addr);
            String host;
            try{ host=java.net.InetAddress.getLocalHost().getHostAddress(); }catch(Exception e){ host="127.0.0.1"; }
            int port=server.port();
            for(String sname: registry.serviceNames()){
                nacos.register(new ServiceInstance(sname, host, port));
            }
        }
    }
    public void stop(){ if(nacos!=null) nacos.close(); server.stop(); }
}