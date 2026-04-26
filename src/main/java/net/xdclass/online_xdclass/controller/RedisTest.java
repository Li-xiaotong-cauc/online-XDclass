package net.xdclass.online_xdclass.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("redis")
public class RedisTest {


    @Autowired
    private StringRedisTemplate redisTemplate;

    @RequestMapping("test_set")
    public String testRedisSet(){


        redisTemplate.opsForValue().set("test:srting","this is a test",60, TimeUnit.SECONDS);


      return null;
    }




}
