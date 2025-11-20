package com.easyrpc.core.metrics;

import io.prometheus.client.Counter;
import io.prometheus.client.Histogram;
import io.prometheus.client.exporter.HTTPServer;
import io.prometheus.client.Gauge;
import io.prometheus.client.hotspot.DefaultExports;

public class MetricsServer {
    public static final Counter requests=Counter.build().name("easyrpc_requests_total").help("requests").labelNames("service","method","side").register();
    public static final Counter errors=Counter.build().name("easyrpc_errors_total").help("errors").labelNames("service","method","side").register();
    public static final Histogram latency=Histogram.build().name("easyrpc_latency_ms").help("latency").buckets(5,10,50,100,200,500,1000,2000).labelNames("service","method","side").register();
    public static final Gauge up=Gauge.build().name("easyrpc_up").help("monitor up status").register();
    private static HTTPServer server;
    public static synchronized void start(int port){ if(server==null){ try{ DefaultExports.initialize(); server=new HTTPServer(port); up.set(1); }catch(Exception e){ throw new RuntimeException(e);} } }
    public static synchronized void stop(){ if(server!=null){ try{ server.close(); }catch(Exception ignore){} server=null; up.set(0); } }
}