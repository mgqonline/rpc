package com.easyrpc.core.lb;

import com.easyrpc.common.model.ServiceInstance;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class RandomLoadBalancer implements LoadBalancer{
    @Override public ServiceInstance select(List<ServiceInstance> instances, Object key){
        if(instances==null||instances.isEmpty()) return null; 
        return instances.get(ThreadLocalRandom.current().nextInt(instances.size()));
    }
}