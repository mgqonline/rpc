package com.easyrpc.core.registry;

import com.easyrpc.common.model.ServiceInstance;
import java.util.*;

public class StaticServiceDirectory {
    private final Map<String, List<ServiceInstance>> map = new HashMap<>();
    public StaticServiceDirectory(String serviceName, List<ServiceInstance> instances){ map.put(serviceName, instances); }
    public List<ServiceInstance> get(String serviceName){ return map.getOrDefault(serviceName, Collections.emptyList()); }
}