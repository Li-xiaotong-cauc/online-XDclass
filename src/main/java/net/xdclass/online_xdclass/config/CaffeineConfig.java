package net.xdclass.online_xdclass.config;


import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class CaffeineConfig {

    @Bean(name = "l1Cache")
    public Cache<String, Object> l1Cache() {
        return Caffeine.newBuilder()
                .initialCapacity(100)
                .maximumSize(1000)
                //基于元素内容的动态过期策略
                .expireAfter(new Expiry<String, Object>() {
                    @Override
                    public long expireAfterCreate(String key, Object value, long currentTime) {
                        // 如果存入的是防穿透的空值标记，在本地内存只让它活极其短暂的 3 秒钟！
                        if ("NULL_VALUE_KEY".equals(value)) {
                            return TimeUnit.SECONDS.toNanos(3);
                        }
                        // 如果是真实的业务数据，让它在本地扛 30 秒并发
                        return TimeUnit.SECONDS.toNanos(30);
                    }

                    @Override
                    public long expireAfterUpdate(String key, Object value, long currentTime, long currentDuration) {
                        return currentDuration; // 更新时不改变原本的过期时间
                    }

                    @Override
                    public long expireAfterRead(String key, Object value, long currentTime, long currentDuration) {
                        return currentDuration; // 访问时不改变原本的过期时间
                    }
                })
                .build();
    }
}
