package net.xdclass.online_xdclass.annotations;


import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface MyCacheGuard {

    /**
     *缓存的key值
     * 支持SpEL表达式
     */
    String cacheKey();

    /**
     * 缓存过期时间 (默认 60 秒)
     * 用于兜底，防止内存无限膨胀
     */
    long ttl() default 60;

    //无效key的过期时间·
    long nullTtl() default 30;

    /**
     * 防穿透开关 (默认开启)
     * 开启后：如果数据库查出来是 null，也会往缓存里塞一个特殊的空值标识，防止黑客疯狂用不存在的 ID 砸库
     */
    boolean preventPenetration() default true;

    /**
     * 防雪崩随机抖动开关 (默认开启)
     * 开启后：会在原本的 ttl 基础上，随机加上几分钟，防止同一批视频缓存同时失效引发雪崩
     */
    boolean randomizeTtl() default true;

    /**
     * 是否开启本地 Guava L1 缓存
     */
    boolean enableL1Cache() default false;

    /**
     * 指定布隆过滤器的name，若没有指定则默认不使用布隆过滤器
     */
    String bloomName() default "";

    /**
     * bloomFilter用于预热的数据，需要SpEL解析
     */
    String bloomValue() default "";

}
