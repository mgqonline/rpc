package com.easyrpc.core.config;

public class ClientOptions {
    private int rateQps = 100;
    private int retryCount = 2;
    private long retryBackoffMs = 200;
    private int breakerMinCalls = 10;
    private double breakerFailRate = 0.5;
    private long breakerOpenMs = 5000L;

    public int getRateQps() { return rateQps; }
    public ClientOptions setRateQps(int rateQps) { this.rateQps = rateQps; return this; }
    public int getRetryCount() { return retryCount; }
    public ClientOptions setRetryCount(int retryCount) { this.retryCount = retryCount; return this; }
    public long getRetryBackoffMs() { return retryBackoffMs; }
    public ClientOptions setRetryBackoffMs(long retryBackoffMs) { this.retryBackoffMs = retryBackoffMs; return this; }
    public int getBreakerMinCalls() { return breakerMinCalls; }
    public ClientOptions setBreakerMinCalls(int breakerMinCalls) { this.breakerMinCalls = breakerMinCalls; return this; }
    public double getBreakerFailRate() { return breakerFailRate; }
    public ClientOptions setBreakerFailRate(double breakerFailRate) { this.breakerFailRate = breakerFailRate; return this; }
    public long getBreakerOpenMs() { return breakerOpenMs; }
    public ClientOptions setBreakerOpenMs(long breakerOpenMs) { this.breakerOpenMs = breakerOpenMs; return this; }
}