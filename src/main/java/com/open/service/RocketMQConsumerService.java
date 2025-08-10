package com.open.service;

import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RocketMQMessageListener(topic = "deleteCache", consumerGroup = "plcopen")
public class RocketMQConsumerService implements RocketMQListener<String> {
    @Autowired
    private RedisTemplate<String,Object> redisTemplate;

    @Override
    public void onMessage(String message) {
        System.out.println("拿到消息"+message+"开始删除");
        redisTemplate.opsForHash().delete("plcopen:test:col",message);
    }
}