package com.easyrpc.core.registry;

import com.easyrpc.common.model.ServiceInstance;
import com.easyrpc.core.lb.LoadBalancer;
import java.util.List;

public class ServiceDiscovery {
    private final CachedServiceDirectory directory; private final LoadBalancer lb;
    public ServiceDiscovery(CachedServiceDirectory directory, LoadBalancer lb){ this.directory=directory; this.lb=lb; }
    public ServiceInstance select(String serviceName, Object key){ List<ServiceInstance> list=directory.get(serviceName); return lb.select(list, key); }
}