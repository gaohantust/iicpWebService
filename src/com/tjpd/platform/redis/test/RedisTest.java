package com.tjpd.platform.redis.test;

import com.tjpd.platform.redis.service.RedisService;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class RedisTest {

    @Test
    public void startRedis() throws InterruptedException {
        AnnotationConfigApplicationContext applicationContext = new AnnotationConfigApplicationContext(InitConfiguretion.class);

        RedisService redisService = (RedisService) applicationContext.getBean("redisService");
        if(redisService != null){
            redisService.set("ABC", "123456");
            redisService.set("EFG", "654321",10);
            System.out.println("----->" + redisService.get("ABC"));
            System.out.println("----->" + redisService.get("EFG"));
            for(int i=10;i>0;i--){
                Thread.sleep(1000);
                System.out.println("----->" + i);
            }
            System.out.println("----->" + redisService.get("EFG"));
        }
    }
}
