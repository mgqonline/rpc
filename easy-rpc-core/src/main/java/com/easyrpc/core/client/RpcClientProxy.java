package com.easyrpc.core.client;

import com.easyrpc.common.proto.RpcProto;
import com.easyrpc.core.serialize.JavaSerializer;
import com.easyrpc.core.serialize.Serializer;
import com.easyrpc.transport.NettyClient;
import java.lang.reflect.InvocationHandler; 
import java.lang.reflect.Method; 
import java.lang.reflect.Proxy; 
import java.util.concurrent.CompletableFuture; 
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import com.easyrpc.core.fault.CircuitBreaker;
import com.easyrpc.core.fault.RetryPolicy;
import com.easyrpc.core.metrics.MetricsServer;
import com.easyrpc.core.fault.RateLimiter;
import com.easyrpc.common.model.ServiceInstance;
import com.easyrpc.core.registry.ServiceDiscovery;
import com.easyrpc.core.config.ClientOptions;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;

public class RpcClientProxy implements InvocationHandler {
    private static final Logger log=LoggerFactory.getLogger(RpcClientProxy.class);
    private final NettyClient client; private final String serviceName; private final Serializer serializer=new JavaSerializer(); private final long timeoutMillis; private static final AtomicLong rid=new AtomicLong(1);
    private final CircuitBreaker cb; private final RetryPolicy retry; private final RateLimiter limiter; private final ServiceDiscovery discovery; private final Class<?> fallbackClass;
    private final ClientOptions options;
    public RpcClientProxy(NettyClient client, Class<?> serviceInterface, long timeoutMillis){ this(client, serviceInterface, timeoutMillis, null, null, null); }
    public RpcClientProxy(NettyClient client, Class<?> serviceInterface, long timeoutMillis, ServiceDiscovery discovery){ this(client, serviceInterface, timeoutMillis, discovery, null, null); }
    public RpcClientProxy(NettyClient client, Class<?> serviceInterface, long timeoutMillis, ServiceDiscovery discovery, Class<?> fallbackClass){ this(client, serviceInterface, timeoutMillis, discovery, fallbackClass, null); }
    public RpcClientProxy(NettyClient client, Class<?> serviceInterface, long timeoutMillis, ServiceDiscovery discovery, Class<?> fallbackClass, ClientOptions options){ this.client=client; this.serviceName=serviceInterface.getName(); this.timeoutMillis=timeoutMillis; this.discovery=discovery; this.fallbackClass=fallbackClass; this.options=options; int qps=optOrEnvInt(options!=null? options.getRateQps(): null, "EASY_RPC_RATE_QPS", 100); int retries=optOrEnvInt(options!=null? options.getRetryCount(): null, "EASY_RPC_RETRY_COUNT", 2); long backoff=optOrEnvLong(options!=null? options.getRetryBackoffMs(): null, "EASY_RPC_RETRY_BACKOFF_MS", 200L); int minCalls=optOrEnvInt(options!=null? options.getBreakerMinCalls(): null, "EASY_RPC_BREAKER_MIN_CALLS", 10); double failRate=optOrEnvDouble(options!=null? options.getBreakerFailRate(): null, "EASY_RPC_BREAKER_FAIL_RATE", 0.5); long openMs=optOrEnvLong(options!=null? options.getBreakerOpenMs(): null, "EASY_RPC_BREAKER_OPEN_MS", 5000L); this.limiter=new RateLimiter(qps); this.retry=new RetryPolicy(retries, backoff); this.cb=new CircuitBreaker(minCalls, failRate, openMs); }

    private int optOrEnvInt(Integer v, String env, int def){ try{ return v!=null? v: Integer.parseInt(System.getenv().getOrDefault(env, String.valueOf(def))); }catch(Exception e){ return def; } }
    private long optOrEnvLong(Long v, String env, long def){ try{ return v!=null? v: Long.parseLong(System.getenv().getOrDefault(env, String.valueOf(def))); }catch(Exception e){ return def; } }
    private double optOrEnvDouble(Double v, String env, double def){ try{ return v!=null? v: Double.parseDouble(System.getenv().getOrDefault(env, String.valueOf(def))); }catch(Exception e){ return def; } }
    @SuppressWarnings("unchecked") public <T>T create(Class<T> iface){ return (T)Proxy.newProxyInstance(iface.getClassLoader(), new Class[]{iface}, this); }
    @Override public Object invoke(Object proxy, Method method, Object[] args) throws Throwable{
        String tid=java.util.UUID.randomUUID().toString();
        RpcProto.RpcRequest.Builder rb=RpcProto.RpcRequest.newBuilder().setService(serviceName).setMethod(method.getName()).setTimestamp(System.currentTimeMillis()).setTraceId(tid);
        org.slf4j.MDC.put("traceId", tid);
        Class<?>[] ptypes=method.getParameterTypes(); if(args!=null){ for(int i=0;i<args.length;i++){ rb.addParamTypes(ptypes[i].getName()); rb.addArgs(String.valueOf(args[i])); } }
        if(!limiter.allow()) throw new RuntimeException("rate limited");
        if(!cb.allow()) throw new RuntimeException("circuit open"); MetricsServer.requests.labels(serviceName, method.getName(), "consumer").inc(); long start=System.currentTimeMillis();
        if(discovery!=null){ ServiceInstance ins=discovery.select(serviceName, args!=null && args.length>0? args[0]: method.getName()); if(ins==null) throw new RuntimeException("no instance"); log.info("select instance {}:{} for {}#{}", ins.getHost(), ins.getPort(), serviceName, method.getName()); client.connectIfNecessary(ins.getHost(), ins.getPort()); }
        RpcProto.RpcResponse resp=null; Throwable last=null;
        for(int attempt=0; attempt<=retry.maxRetries(); attempt++){
            long id=rid.getAndIncrement();
            try{
                CompletableFuture<RpcProto.RpcResponse> f=client.send(id, rb.build());
                resp=f.get(timeoutMillis, TimeUnit.MILLISECONDS);
                cb.recordSuccess(); break;
            }catch(Throwable t){ last=t; cb.recordFailure(); if(attempt<retry.maxRetries()){ try{ Thread.sleep(retry.backoffMs()); }catch(InterruptedException ignored){} } }
        }
        if(resp==null){ MetricsServer.errors.labels(serviceName, method.getName(), "consumer").inc(); org.slf4j.MDC.remove("traceId"); if(fallbackClass!=null){ try{ Object fb=fallbackClass.newInstance(); return method.invoke(fb, args);}catch(Throwable ignore){} } throw new RuntimeException("rpc failed", last); }
        if(!resp.getSuccess()){ throw new RuntimeException(resp.getErrorType()+": "+resp.getErrorMessage()); }
        if(method.getReturnType()==void.class){ MetricsServer.latency.labels(serviceName, method.getName(), "consumer").observe(System.currentTimeMillis()-start); org.slf4j.MDC.remove("traceId"); return null; }
        Object r=resp.getData(); MetricsServer.latency.labels(serviceName, method.getName(), "consumer").observe(System.currentTimeMillis()-start); org.slf4j.MDC.remove("traceId"); return r;
    }
}