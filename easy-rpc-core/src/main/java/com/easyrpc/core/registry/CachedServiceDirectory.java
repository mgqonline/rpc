package com.easyrpc.core.registry;

import com.easyrpc.common.model.ServiceInstance;
import com.easyrpc.registry.Registry;
import com.easyrpc.registry.RegistryListener;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class CachedServiceDirectory {
    private final Registry registry; private final ConcurrentHashMap<String, List<ServiceInstance>> cache=new ConcurrentHashMap<>();
    public CachedServiceDirectory(Registry registry){ this.registry=registry; }
    public void subscribe(String serviceName){ registry.subscribe(serviceName, new RegistryListener(){ @Override public void onChange(String sn, List<ServiceInstance> instances){ cache.put(sn, instances); } }); }
    public List<ServiceInstance> get(String serviceName){ return cache.getOrDefault(serviceName, registry.discover(serviceName)); }
}