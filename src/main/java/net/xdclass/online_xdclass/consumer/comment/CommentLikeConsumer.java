package net.xdclass.online_xdclass.consumer.comment;

import net.xdclass.online_xdclass.message.comment.CommentLikeMessage;
import net.xdclass.online_xdclass.message.config.RabbitMQConfig;
import net.xdclass.online_xdclass.service.CommentService;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class CommentLikeConsumer {

    @Autowired
    private CommentService commentService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @RabbitListener(queues = RabbitMQConfig.COMMENT_LIKE_SYNC_QUEUE,
    concurrency = "5"
    )
    public void commentLikeListener(CommentLikeMessage message){

        //每个评论拥有自己独立的一个 Hash 桶
        String hashKey = "comment_like_status:" + message.getCommentId();
        // Field 只需要存 userId 即可
        String fieldKey = String.valueOf(message.getUserId());

        Object cacheObj = redisTemplate.opsForHash().get(hashKey,fieldKey);
        Integer cacheAction = cacheObj != null ? Integer.parseInt(cacheObj.toString()) : null;

        /**
         * 落库前检查Redis中的action，保持最终一致性，如果message中的action与Redis中的不一致 则直接丢弃该消息 以Redis中的最新值为准
         * 如果Redis中的action为空 则说明在消息在MQ中等待的过程中 Redis 已过期  此为极少数情况
         * 如果Redis已过期 则继续进行落库操作 让mapper层的检查锁去兜底
         * 若Redis未过期 则检查action一致性 确定落库操作是否继续进行
         */
        if(cacheAction != null){
            //检查action一致性，若不一致则丢弃该消息
            boolean actionEquals = cacheAction.equals(message.getStatus());
            if(actionEquals){
                //落库操作
                commentService.consumerToggle(message);
            }
            //action不一致的消息走到这里，将会被丢弃
        }
        else{
            //落库操作
            commentService.consumerToggle(message);
        }
    }
}
