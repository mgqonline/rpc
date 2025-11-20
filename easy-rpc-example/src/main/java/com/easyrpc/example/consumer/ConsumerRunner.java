package com.easyrpc.example.consumer;

import org.springframework.stereotype.Component;
import org.springframework.boot.CommandLineRunner;
import com.easyrpc.core.annotation.RpcReference;
import com.easyrpc.core.annotation.RpcFallback;
import com.easyrpc.example.api.GreetingService;
import com.easyrpc.example.provider.GreetingServiceFallback;

@Component
public class ConsumerRunner implements CommandLineRunner {
    @RpcFallback(GreetingServiceFallback.class)
    @RpcReference(interfaceClass = GreetingService.class, timeoutMillis = "3000")
    private GreetingService greetingService;
    @Override public void run(String... args){
        System.out.println(greetingService.hello("userA"));
        System.out.println(greetingService.hello("userB"));
        System.out.println(greetingService.hello("userA"));
    }
}