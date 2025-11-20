package com.easyrpc.core.fault;

public class RetryPolicy {
    private final int maxRetries; private final long backoffMs;
    public RetryPolicy(int maxRetries, long backoffMs){ this.maxRetries=maxRetries; this.backoffMs=backoffMs; }
    public int maxRetries(){ return maxRetries; }
    public long backoffMs(){ return backoffMs; }
}