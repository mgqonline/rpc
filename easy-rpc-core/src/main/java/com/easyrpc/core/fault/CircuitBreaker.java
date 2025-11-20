package com.easyrpc.core.fault;

import java.util.concurrent.atomic.AtomicInteger;

public class CircuitBreaker {
    public enum State { CLOSED, OPEN, HALF_OPEN }
    private volatile State state=State.CLOSED; 
    private final AtomicInteger total=new AtomicInteger();
    private final AtomicInteger failures=new AtomicInteger();
    private final int minCalls; private final double failRate; 
    private long openUntil=0L; private final long openMs;
    public CircuitBreaker(){ this(10, 0.5, 5000L); }
    public CircuitBreaker(int minCalls, double failRate, long openMs){ this.minCalls=minCalls; this.failRate=failRate; this.openMs=openMs; }
    public boolean allow(){
        long now=System.currentTimeMillis();
        if(state==State.OPEN){ if(now>=openUntil){ state=State.HALF_OPEN; return true; } return false; }
        return true;
    }
    public void recordSuccess(){ if(state==State.HALF_OPEN){ state=State.CLOSED; total.set(0); failures.set(0);} else total.incrementAndGet(); }
    public void recordFailure(){ int t=total.incrementAndGet(); int f=failures.incrementAndGet(); if(t>=minCalls && ((double)f/t)>=failRate){ state=State.OPEN; openUntil=System.currentTimeMillis()+openMs; total.set(0); failures.set(0);} }
}