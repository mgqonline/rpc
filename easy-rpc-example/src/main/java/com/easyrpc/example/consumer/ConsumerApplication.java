package com.easyrpc.example.consumer;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.SpringApplication;
import com.easyrpc.starter.EnableEasyRpc;

@SpringBootApplication
@EnableEasyRpc
public class ConsumerApplication {
    public static void main(String[] args){ SpringApplication.run(ConsumerApplication.class, args); }
}