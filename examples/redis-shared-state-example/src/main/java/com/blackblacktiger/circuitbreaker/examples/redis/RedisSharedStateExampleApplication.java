package com.blackblacktiger.circuitbreaker.examples.redis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RedisSharedStateExampleApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedisSharedStateExampleApplication.class, args);
    }
}
