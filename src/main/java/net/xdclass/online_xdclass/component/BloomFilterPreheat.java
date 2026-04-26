package net.xdclass.online_xdclass.component;

import net.xdclass.online_xdclass.repository.mapper.VideoMapper;
import org.redisson.api.RBloomFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;

@Component
public class BloomFilterPreheat {

    @Autowired
    @Qualifier("video_filter")
    private RBloomFilter<String> videoBloomFilter;

    @Autowired
    private VideoMapper videoMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @PostConstruct
    public void videoFilterPreheat(){

        //在此处尝试初始化布隆过滤器 若此值返回为false 则说明Redis中已有该过滤器的信息 无需再次预热
        boolean filterNotExist = videoBloomFilter.tryInit(1000, 0.01);

        if(!filterNotExist){
            System.out.println("已有此布隆过滤器 无需预热 可直接使用");
        }else{

            Integer lastId = 0;
            Integer batchSize = 1000;

            while(true){

                List<Integer> ids = videoMapper.selectIdsBatch(lastId, batchSize);

                if(ids == null || ids.isEmpty()){
                    break;
                }

                for(Integer id:ids){
                    videoBloomFilter.add(String.valueOf(id));
                }

                lastId = ids.get(ids.size() - 1);

            }

            System.out.println("布隆过滤器预热完成 已可投入使用");

        }

    }

}
