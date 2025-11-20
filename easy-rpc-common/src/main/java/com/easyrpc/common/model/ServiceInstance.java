package com.easyrpc.common.model;

import java.util.Objects;

public class ServiceInstance {
    private final String serviceName; private final String host; private final int port;
    public ServiceInstance(String serviceName, String host, int port){ this.serviceName=serviceName; this.host=host; this.port=port; }
    public String getServiceName(){return serviceName;} public String getHost(){return host;} public int getPort(){return port;}
    @Override public boolean equals(Object o){ if(this==o) return true; if(!(o instanceof ServiceInstance)) return false; ServiceInstance that=(ServiceInstance)o; return port==that.port && Objects.equals(serviceName,that.serviceName) && Objects.equals(host,that.host);} 
    @Override public int hashCode(){ return Objects.hash(serviceName, host, port);} 
    @Override public String toString(){ return host+":"+port; }
}