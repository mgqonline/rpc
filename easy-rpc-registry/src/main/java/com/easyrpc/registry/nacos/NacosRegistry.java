package com.easyrpc.registry.nacos;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.pojo.Instance;
import com.easyrpc.common.model.ServiceInstance;
import com.easyrpc.registry.Registry;
import com.easyrpc.registry.RegistryListener;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import java.util.*;

public class NacosRegistry implements Registry {
    private static final Logger log= LoggerFactory.getLogger(NacosRegistry.class);
    private final NamingService naming;
    public NacosRegistry(String serverAddr){
        try{ this.naming=NacosFactory.createNamingService(serverAddr);}catch(Exception e){ throw new RuntimeException(e);} 
    }
    @Override public void register(ServiceInstance instance){
        try{
            Instance nacosInstance=new Instance(); nacosInstance.setIp(instance.getHost()); nacosInstance.setPort(instance.getPort());
            naming.registerInstance(instance.getServiceName(), nacosInstance);
        }catch(Exception e){ log.error("register failed", e); }
    }
    @Override public List<ServiceInstance> discover(String serviceName){
        try{
            List<Instance> list=naming.getAllInstances(serviceName);
            List<ServiceInstance> out=new ArrayList<>();
            for(Instance i:list){ out.add(new ServiceInstance(serviceName, i.getIp(), i.getPort())); }
            return out;
        }catch(Exception e){ log.error("discover failed", e); return Collections.emptyList(); }
    }
    @Override public void subscribe(String serviceName, RegistryListener listener){
        try{
            naming.subscribe(serviceName, event -> listener.onChange(serviceName, discover(serviceName)));
        }catch(Exception e){ log.error("subscribe failed", e); }
    }
    @Override public void close(){ try{ naming.shutDown(); }catch(Exception ignore){} }
}