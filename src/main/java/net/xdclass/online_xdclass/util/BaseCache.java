package net.xdclass.online_xdclass.util;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class BaseCache {

    //获取10分钟缓存，10分钟内未访问则过期，过期后从数据库中加载
    private Cache<String,Object> tenMinuteCache = CacheBuilder.newBuilder()
            .initialCapacity(10)  //设置缓存初始大小，应合理设置，后续可扩容
            .maximumSize(100)   //最大值
            .concurrencyLevel(5)    //并发数
            .expireAfterWrite(600, TimeUnit.SECONDS)    //过期时间：写入后十分钟过期
            .recordStats()     //统计缓存命中率
            .build();


    private Cache<String,Object> oneHourCache = CacheBuilder.newBuilder()
            .initialCapacity(10)  //设置缓存初始大小，应合理设置，后续可扩容
            .maximumSize(100)   //最大值
            .concurrencyLevel(5)    //并发数
            .expireAfterWrite(3600, TimeUnit.SECONDS)    //过期时间：写入后一小时过期
            .recordStats()     //统计缓存命中率
            .build();


    public Cache<String, Object> getOneHourCache() {
        return oneHourCache;
    }

    public void setOneHourCache(Cache<String, Object> oneHourCache) {
        this.oneHourCache = oneHourCache;
    }

    public Cache<String, Object> getTenMinuteCache() {
        return tenMinuteCache;
    }

    public void setTenMinuteCache(Cache<String, Object> tenMinuteCache) {
        this.tenMinuteCache = tenMinuteCache;
    }
}
