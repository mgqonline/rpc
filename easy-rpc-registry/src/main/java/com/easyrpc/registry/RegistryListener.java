package com.easyrpc.registry;

import com.easyrpc.common.model.ServiceInstance;
import java.util.List;

public interface RegistryListener {
    void onChange(String serviceName, List<ServiceInstance> instances);
}