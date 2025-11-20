package com.easyrpc.core.lb;

import com.easyrpc.common.model.ServiceInstance;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ConsistentHashLoadBalancer implements LoadBalancer{
    private final int virtualNodes=128;
    @Override public ServiceInstance select(List<ServiceInstance> instances, Object key){
        if(instances==null||instances.isEmpty()) return null; 
        TreeMap<Long, ServiceInstance> ring=new TreeMap<>();
        for(ServiceInstance ins:instances){
            for(int i=0;i<virtualNodes;i++){ ring.put(hash(ins.toString()+"#"+i), ins); }
        }
        long h=hash(String.valueOf(key)); Map.Entry<Long, ServiceInstance> e=ring.ceilingEntry(h);
        return e!=null?e.getValue():ring.firstEntry().getValue();
    }
    private long hash(String s){ byte[] b=s.getBytes(StandardCharsets.UTF_8); long h=1469598103934665603L; for(byte x:b){ h^=x; h*=1099511628211L;} return h; }
}