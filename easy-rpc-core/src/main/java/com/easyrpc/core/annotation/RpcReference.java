package com.easyrpc.core.annotation;

import java.lang.annotation.*;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RpcReference { 
    Class<?> interfaceClass(); 
    String timeoutMillis() default "3000"; 
}