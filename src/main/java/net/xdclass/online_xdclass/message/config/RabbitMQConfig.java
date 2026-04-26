package net.xdclass.online_xdclass.message.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

@Configuration
public class RabbitMQConfig {

    public static final String COMMENT_LIKE_SYNC_QUEUE = "comment.like.sync.queue";
    public static final String COMMENT_LIKE_SYNC_EXCHANGE = "comment.like.sync.exchange";
    //用通配符捕获所有评论 生产者发送消息时再动态的拼凑路由键
    public static final String COMMENT_LIKE_SYNC_BINDING = "comment.like.#";

    public static final String COMMENT_PUB_QUEUE = "comment.pub.queue";
    public static final String COMMENT_PUB_EXCHANGE = "comment.pub.exchange";
    //生产者发送时在此后拼接上videoId + rootId
    public static final String COMMENT_PUB_BINDING = "comment.pub.#";

    /**
     * 修改原生的序列化规则
     */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean("commentLikeQueue")
    public Queue commentLikeQueue(){
        return QueueBuilder.durable(COMMENT_LIKE_SYNC_QUEUE).build();
    }

    @Bean("commentLikeExchange")
    public TopicExchange commentLikeExchange(){
        return ExchangeBuilder.topicExchange(COMMENT_LIKE_SYNC_EXCHANGE).durable(true).build();
    }

    @Bean("commentLikeBinding")
    public Binding commentLikeBinding(@Qualifier("commentLikeQueue") Queue queue,
                                      @Qualifier("commentLikeExchange") TopicExchange exchange){
        return BindingBuilder.bind(queue).to(exchange).with(COMMENT_LIKE_SYNC_BINDING);
    }

    @Bean("commentPubQueue")
    public Queue commentPubQueue(){
        return QueueBuilder.durable(COMMENT_PUB_QUEUE).build();
    }

    @Bean("commentPubExchange")
    public TopicExchange commentPubExchange(){
        return ExchangeBuilder.topicExchange(COMMENT_PUB_EXCHANGE).durable(true).build();
    }

    @Bean("commentPubBinding")
    public Binding commentPubBinding(@Qualifier("commentPubQueue") Queue queue,
                                     @Qualifier("commentPubExchange") TopicExchange exchange){
        return BindingBuilder.bind(queue).to(exchange).with(COMMENT_PUB_BINDING);
    }

}
