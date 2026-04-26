package net.xdclass.online_xdclass.aspect;


import com.github.benmanes.caffeine.cache.Cache;
import net.xdclass.online_xdclass.annotations.MyCacheGuard;
import net.xdclass.online_xdclass.enums.BizCodeEnum;
import net.xdclass.online_xdclass.exception.BizException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;

@Aspect
@Component
public class CacheAspect {

    private final SpelExpressionParser parser = new SpelExpressionParser();

    private final DefaultParameterNameDiscoverer discoverer = new DefaultParameterNameDiscoverer();

    @Autowired
    @Qualifier("l1Cache")
    private Cache<String,Object> l1Cache;

    @Autowired
    private RedisTemplate redisTemplate;

    @Autowired
    private RedissonClient redissonClient;

    //TODO 锁的粒度太粗 应使用Caffeine维护一个Map  即 Cache<String,ReentrantLock>
    private final ReentrantLock lock = new ReentrantLock();

    private final ConcurrentHashMap<String, RBloomFilter<Object>> bloomFilterPool = new ConcurrentHashMap<>();

    /**
     * 此环绕通知主要代理需要大量查询热点视频数据的接口
     * @param joinPoint 切入点
     * @param myCacheGuard 自定义注解
     * @return Object
     * @throws Throwable 此非显式抛出的异常 将被捕获并返回为未知异常
     */
    @Around("@annotation(myCacheGuard)")
    public Object around(ProceedingJoinPoint joinPoint, MyCacheGuard myCacheGuard)throws Throwable{

        //将SpEL表达式解析为真实的key
        String realCacheKey = parseSpel(myCacheGuard.cacheKey(),joinPoint);

        Object cacheObj = this.queryFromCache(realCacheKey,myCacheGuard.enableL1Cache());
        //handleNullValue方法将会检查其是否是标记的空值，如果检查结果是空值，将会直接向Controller返回空值，不会再查找数据库 防御缓存穿透
        if(cacheObj != null)  return handleNullValue(cacheObj);

        //经过布隆过滤器过滤
        String bloomName = myCacheGuard.bloomName();
        if(bloomName != null && !bloomName.isEmpty()){

            String bloomValueSpEL = myCacheGuard.bloomValue();
            String realBloomValue = this.parseSpel(bloomValueSpEL,joinPoint);

            RBloomFilter<Object> bloomFilter = bloomFilterPool.computeIfAbsent(
                    bloomName,
                    k -> redissonClient.getBloomFilter(k)
            );

            if(!bloomFilter.contains(realBloomValue)){

//                //此处应向缓存中写入标记的空值 提高性能
//                this.putIntoCache(realCacheKey,null,myCacheGuard);    不可这样写 否则会被UUID攻击塞满L1和L2

                //过滤结果为不存在 返回null
                return null;
            }
        }

        //二级缓存未命中，将加锁 只允许一个线程访问数据库
        //缓存皆未命中的线程将到此处不停试探缓存中是否有值，若没有则会试图抢夺锁 到数据库中查找数据
        //没有争夺到锁的线程将会指数退避 并且不停尝试从缓存中获取数据
        int retry = 0;
        while(retry <= 10){

            //尝试获得锁
            if (lock.tryLock()) {

                try {
                    //双重检查 防止当前线程抢到锁时已有其他线程 回填 数据到了缓存中
                    cacheObj = this.queryFromCache(realCacheKey,myCacheGuard.enableL1Cache());
                    if(cacheObj != null)  return handleNullValue(cacheObj);


                    //放行原方法，从数据库获得数据
                    Object dbData = joinPoint.proceed();
                    //检查是否为空，若为空则写入空值到缓存，并抛出异常
                    putIntoCache(realCacheKey,dbData, myCacheGuard);

                    return dbData;

                } finally {
                    //最终必须释放锁 否则将会引发死锁
                    lock.unlock();
                }
            }
            //未抢到锁的线程在此进行指数退避，最大重试次数十次，超时则由前端报告服务繁忙
            long jitter = (long)(Math.random() * 20);         //设置抖动时间 防止惊群
            long waitMillis = Math.min(500, (1L << retry) * 20 + jitter);
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(waitMillis));
            retry++;

            //休眠后，所有线程重试查找缓存
            cacheObj = this.queryFromCache(realCacheKey,myCacheGuard.enableL1Cache());
            if(cacheObj != null)  return handleNullValue(cacheObj);

        }
        //超过最大尝试次数未获得数据 降级返回或者提示服务繁忙
        throw new BizException(BizCodeEnum.SERVICE_BUSY);
    }

    private void putIntoCache(String cacheKey,Object dbData,MyCacheGuard guard){

        boolean isNullValue = dbData == null;

        //TODO 避免使用魔法字符串
        Object dataToCache = isNullValue ? "NULL_VALUE_KEY" : dbData;

        long baseTtl = isNullValue ? guard.nullTtl() : guard.ttl();

        //防雪崩：只有正常数据才需要加随机抖动，空值没必要抖动
        if (!isNullValue && guard.randomizeTtl()) {
            long randomJitter = (long) (Math.random() * 300);
            baseTtl += randomJitter;
        }

        //写入L2
        redisTemplate.opsForValue().set(cacheKey, dataToCache, baseTtl, TimeUnit.SECONDS);
        //写入L1
        if (guard.enableL1Cache()) {
            l1Cache.put(cacheKey, dataToCache);
        }

    }

    /**
     * 检查此key是否为标记的无效key
     * @param data 传入的数据对象 需检查其是否是标记的空值
     * @return 若检查出为标记的无效key 将返回空 否则返回实际查找到的值
     */
    private Object handleNullValue(Object data){

        if("NULL_VALUE_KEY".equals(data)){
            return null;
        }

        return data;

    }

    private Object queryFromCache(String cacheKey, Boolean enableL1Cache){
        //本地缓存L1
        if(enableL1Cache){

            Object l1Result = l1Cache.getIfPresent(cacheKey);
            if(l1Result != null) {
                return l1Result;
            }
        }

        //二级缓存Redis查询
        Object l2Result = redisTemplate.opsForValue().get(cacheKey);
        if(l2Result != null){

            if(enableL1Cache)
                l1Cache.put(cacheKey,l2Result);   //回填L1

            return l2Result;
        }
        //一二级缓存均为命中 返回null
        return null;
    }


    /**
     * 此方法用于解析SpEL表达式
     * @param spel 表达式
     * @param joinPoint 切入点
     * @return 真实的key
     */
    private String parseSpel(String spel, ProceedingJoinPoint joinPoint) {
        //获取方法签名和被拦截的方法对象
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        //抓取方法真实的参数名数组 和 真实的参数值数组
        String[] paramNames = discoverer.getParameterNames(method); //参数名
        Object[] args = joinPoint.getArgs();            //真实的值

        //准备 SpEL 的上下文环境
        EvaluationContext context = new StandardEvaluationContext();
        if (paramNames != null) {
            for (int i = 0; i < paramNames.length; i++) {
                // 将参数名和对应的参数值绑定到上下文中
                context.setVariable(paramNames[i], args[i]);
            }
        }

        //SpEL 引擎根据上下文解析
        Expression expression = parser.parseExpression(spel, new org.springframework.expression.common.TemplateParserContext());
        return expression.getValue(context, String.class);
    }


}
