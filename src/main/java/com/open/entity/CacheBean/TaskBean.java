package com.open.entity.CacheBean;

import lombok.Setter;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class TaskBean implements Runnable{

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    @Setter
    private Integer projectId;

    @Override
    public void run() {
        try {
            Thread.sleep(2000);
            rocketMQTemplate.convertAndSend("deleteCache", projectId.toString());
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}
