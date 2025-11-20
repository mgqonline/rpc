package com.easyrpc.core.lb;

import com.easyrpc.common.model.ServiceInstance;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinLoadBalancer implements LoadBalancer{
    private final AtomicInteger idx=new AtomicInteger();
    @Override public ServiceInstance select(List<ServiceInstance> instances, Object key){
        if(instances==null||instances.isEmpty()) return null; int i=Math.abs(idx.getAndIncrement());
        return instances.get(i%instances.size());
    }
}