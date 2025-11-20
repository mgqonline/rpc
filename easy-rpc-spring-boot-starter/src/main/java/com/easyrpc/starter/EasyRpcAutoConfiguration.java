package com.easyrpc.starter;

import com.easyrpc.core.annotation.RpcReference;
import com.easyrpc.core.client.RpcClientProxy;
import com.easyrpc.transport.NettyClient;
import com.easyrpc.core.lb.RandomLoadBalancer;
import com.easyrpc.core.registry.ServiceDiscovery;
import com.easyrpc.core.registry.CachedServiceDirectory;
import com.easyrpc.core.registry.StaticServiceDirectory;
import com.easyrpc.registry.nacos.NacosRegistry;
import com.easyrpc.core.annotation.RpcFallback;
import com.easyrpc.core.config.ClientOptions;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import java.lang.reflect.Field;

@Configuration
@EnableConfigurationProperties(EasyRpcProperties.class)
public class EasyRpcAutoConfiguration {
    @Bean public NettyClient nettyClient(){ return new NettyClient(); }
    @Bean public BeanPostProcessor rpcReferenceInjector(NettyClient client, EasyRpcProperties props){
        return new BeanPostProcessor(){
            @Override public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                for(Field f:bean.getClass().getDeclaredFields()){
                    RpcReference ref=f.getAnnotation(RpcReference.class);
                    if(ref!=null){
                        try{
                            String addr = props.getRegistryAddress();
                            RpcFallback fb=f.getAnnotation(RpcFallback.class);
                            Class<?> fbClass= fb!=null ? fb.value() : null;
                            RpcClientProxy proxy;
                            ClientOptions opt=new ClientOptions()
                                    .setRateQps(props.getRateQps())
                                    .setRetryCount(props.getRetryCount())
                                    .setRetryBackoffMs(props.getRetryBackoffMs())
                                    .setBreakerMinCalls(props.getBreakerMinCalls())
                                    .setBreakerFailRate(props.getBreakerFailRate())
                                    .setBreakerOpenMs(props.getBreakerOpenMs());
                            if(addr!=null && !addr.isEmpty()){
                                NacosRegistry reg=new NacosRegistry(addr);
                                CachedServiceDirectory dir=new CachedServiceDirectory(reg);
                                dir.subscribe(ref.interfaceClass().getName());
                                com.easyrpc.core.lb.LoadBalancer lb;
                                String lbType = props.getLoadBalancer();
                                if("roundRobin".equalsIgnoreCase(lbType)) lb = new com.easyrpc.core.lb.RoundRobinLoadBalancer();
                                else if("consistentHash".equalsIgnoreCase(lbType)) lb = new com.easyrpc.core.lb.ConsistentHashLoadBalancer();
                                else lb = new RandomLoadBalancer();
                                ServiceDiscovery discovery=new ServiceDiscovery(dir, lb);
                                proxy=new RpcClientProxy(client, ref.interfaceClass(), Long.parseLong(ref.timeoutMillis()), discovery, fbClass, opt);
                            }else if(props.getStaticEndpoints()!=null && !props.getStaticEndpoints().isEmpty()){
                                String[] eps=props.getStaticEndpoints().split(","); java.util.List<com.easyrpc.common.model.ServiceInstance> list=new java.util.ArrayList<>();
                                for(String ep:eps){ String[] hp=ep.trim().split(":"); if(hp.length==2){ list.add(new com.easyrpc.common.model.ServiceInstance(ref.interfaceClass().getName(), hp[0], Integer.parseInt(hp[1])));} }
                                StaticServiceDirectory sdir=new StaticServiceDirectory(ref.interfaceClass().getName(), list);
                                com.easyrpc.core.lb.LoadBalancer lb;
                                String lbType = props.getLoadBalancer();
                                if("roundRobin".equalsIgnoreCase(lbType)) lb = new com.easyrpc.core.lb.RoundRobinLoadBalancer();
                                else if("consistentHash".equalsIgnoreCase(lbType)) lb = new com.easyrpc.core.lb.ConsistentHashLoadBalancer();
                                else lb = new RandomLoadBalancer();
                                ServiceDiscovery discovery=new ServiceDiscovery(new com.easyrpc.core.registry.CachedServiceDirectory(new com.easyrpc.registry.Registry(){ public void register(com.easyrpc.common.model.ServiceInstance i){} public java.util.List<com.easyrpc.common.model.ServiceInstance> discover(String s){ return list; } public void subscribe(String s, com.easyrpc.registry.RegistryListener l){} public void close(){} }), lb);
                                proxy=new RpcClientProxy(client, ref.interfaceClass(), Long.parseLong(ref.timeoutMillis()), discovery, fbClass, opt);
                            }else{
                                client.connect("127.0.0.1", 8088);
                                proxy=new RpcClientProxy(client, ref.interfaceClass(), Long.parseLong(ref.timeoutMillis()), null, fbClass, opt);
                            }
                            Object p=proxy.create(ref.interfaceClass());
                            f.setAccessible(true); f.set(bean, p);
                        }catch(Exception e){ throw new RuntimeException(e); }
                    }
                }
                return bean;
            }
        };
    }
}