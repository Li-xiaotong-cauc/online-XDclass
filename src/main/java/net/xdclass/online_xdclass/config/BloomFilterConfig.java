package net.xdclass.online_xdclass.config;


import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
public class BloomFilterConfig {

    @Autowired
    private RedissonClient redissonClient;

    @Bean("video_filter")
    public RBloomFilter<String> videoBloomFilter(){

        RBloomFilter<String> videoBloomFilter = redissonClient.getBloomFilter("filter:bloom:video");

        return videoBloomFilter;
    }


}
