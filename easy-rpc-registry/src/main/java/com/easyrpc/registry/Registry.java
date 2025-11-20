package com.easyrpc.registry;

import com.easyrpc.common.model.ServiceInstance;
import java.util.List;

public interface Registry {
    void register(ServiceInstance instance);
    List<ServiceInstance> discover(String serviceName);
    void subscribe(String serviceName, RegistryListener listener);
    void close();
}