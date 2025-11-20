package com.easyrpc.core.fault;

import java.util.concurrent.atomic.AtomicInteger;

public class RateLimiter {
    private final int limitQps; private final long windowMs=1000; private long windowStart=System.currentTimeMillis(); private final AtomicInteger count=new AtomicInteger();
    public RateLimiter(int limitQps){ this.limitQps=limitQps; }
    public synchronized boolean allow(){ long now=System.currentTimeMillis(); if(now-windowStart>=windowMs){ windowStart=now; count.set(0);} return count.incrementAndGet()<=limitQps; }
}