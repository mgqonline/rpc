package com.easyrpc.core.lb;

import com.easyrpc.common.model.ServiceInstance;
import java.util.List;

public interface LoadBalancer {
    ServiceInstance select(List<ServiceInstance> instances, Object key);
}