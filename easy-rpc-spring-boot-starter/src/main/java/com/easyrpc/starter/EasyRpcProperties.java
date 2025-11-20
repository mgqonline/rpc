package com.easyrpc.starter;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "easy.rpc")
public class EasyRpcProperties {
    private String registryAddress = "";
    private String loadBalancer = "random";
    private String staticEndpoints = "";
    private int rateQps = 100;
    private int retryCount = 2;
    private long retryBackoffMs = 200;
    private int breakerMinCalls = 10;
    private double breakerFailRate = 0.5;
    private long breakerOpenMs = 5000;

    public String getRegistryAddress() { return registryAddress; }
    public void setRegistryAddress(String registryAddress) { this.registryAddress = registryAddress; }
    public String getLoadBalancer() { return loadBalancer; }
    public void setLoadBalancer(String loadBalancer) { this.loadBalancer = loadBalancer; }
    public String getStaticEndpoints() { return staticEndpoints; }
    public void setStaticEndpoints(String staticEndpoints) { this.staticEndpoints = staticEndpoints; }
    public int getRateQps() { return rateQps; }
    public void setRateQps(int rateQps) { this.rateQps = rateQps; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public long getRetryBackoffMs() { return retryBackoffMs; }
    public void setRetryBackoffMs(long retryBackoffMs) { this.retryBackoffMs = retryBackoffMs; }
    public int getBreakerMinCalls() { return breakerMinCalls; }
    public void setBreakerMinCalls(int breakerMinCalls) { this.breakerMinCalls = breakerMinCalls; }
    public double getBreakerFailRate() { return breakerFailRate; }
    public void setBreakerFailRate(double breakerFailRate) { this.breakerFailRate = breakerFailRate; }
    public long getBreakerOpenMs() { return breakerOpenMs; }
    public void setBreakerOpenMs(long breakerOpenMs) { this.breakerOpenMs = breakerOpenMs; }
}