package com.easyrpc.core.registry;

import java.util.concurrent.ConcurrentHashMap;

public class LocalServiceRegistry {
    private final ConcurrentHashMap<String,Object> services=new ConcurrentHashMap<>();
    public void register(String interfaceName,Object impl){ services.put(interfaceName,impl); }
    public Object lookup(String interfaceName){ return services.get(interfaceName); }
    public java.util.Set<String> serviceNames(){ return new java.util.HashSet<>(services.keySet()); }
}