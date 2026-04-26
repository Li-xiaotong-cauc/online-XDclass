package net.xdclass.online_xdclass.consumer.comment;

import net.xdclass.online_xdclass.enums.BizCodeEnum;
import net.xdclass.online_xdclass.exception.BizException;
import net.xdclass.online_xdclass.message.comment.CommentPubMessage;
import net.xdclass.online_xdclass.message.config.RabbitMQConfig;
import net.xdclass.online_xdclass.model.entity.Comment;
import net.xdclass.online_xdclass.service.CommentService;
import net.xdclass.online_xdclass.vo.CommentVO;
import net.xdclass.online_xdclass.vo.CursorPageVO;
import net.xdclass.online_xdclass.vo.UserVO;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Component
public class CommentPubConsumer {

    @Autowired
    private CommentService commentService;

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private RedisTemplate redisTemplate;

    // 常量化，干掉魔术字符串
    private static final String CURSOR_FIRST_PAGE = "Long.MAX_VALUE";

    @Transactional(rollbackFor = Exception.class)
    @RabbitListener(queues = RabbitMQConfig.COMMENT_PUB_QUEUE, concurrency = "5")
    public void commentPubListener(CommentPubMessage commentPubMessage) {

        Comment comment = commentPubMessage.getComment();
        UserVO  userInfo = commentPubMessage.getUserInfo();

        //先落库 (由 MyBatis 自动回填 ID)
        commentService.saveCommentToDb(comment);

        Integer videoId = comment.getVideoId();
        Long rootId = comment.getRootId();

        // 2. 极致优雅的 Lambda 缓存更新连招
        // 尝试更新 NEW (最新) 排序的第一页
        executeWithLock(videoId, rootId, "NEW",
                () -> checkAndUpdateCache(videoId, rootId, "NEW", comment,userInfo));

        // 尝试更新 HOT (最热) 排序的第一页
        executeWithLock(videoId, rootId, "HOT",
                () -> checkAndUpdateCache(videoId, rootId, "HOT", comment,userInfo));
    }

    /**
     * 将“分布式锁”的样板代码彻底封装
     * 传入具体要执行的业务逻辑 (Runnable)
     */
    private void executeWithLock(Integer videoId, Long rootId, String sortType, Runnable action) {
        String lockKey = String.format("comment_page:lock:video:%s:rootId:%s:sortType:%s:cursor:%s",
                videoId, rootId, sortType, CURSOR_FIRST_PAGE);

        RLock lock = redissonClient.getLock(lockKey);
        try {
            // 尝试加锁：最多等 2 秒，锁的租期 10 秒
            if (lock.tryLock(2, 10, TimeUnit.SECONDS)) {
                // 进来的 checkAndUpdateCache 逻辑
                action.run();
            } else {
                // 极端高并发下抢锁失败：说明别人正在更新这一页，直接放弃更新即可。
                // 有数据库兜底，缓存过期后会重新加载。
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            // 记录日志...
        } finally {
            // 严谨的释放锁判断 锁只能由持有锁的线程释放
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 真正干活的地方：从 Redis 揪出数据 -> 拼接 -> 塞回去
     */
    private void checkAndUpdateCache(Integer videoId, Long rootId, String sortType, Comment comment,UserVO userInfo) {

        String cacheKey = String.format("comment_page:video:%s:rootId:%s:sortType:%s:cursor:%s",
                videoId, rootId, sortType, CURSOR_FIRST_PAGE);

        Object cachePage = redisTemplate.opsForValue().get(cacheKey);

        //得到新的CommentVO，稍后决定是否要插入到缓存中
        CommentVO commentVO = parseToCommentVO(comment,userInfo);

        if(cachePage == null){
            //如果缓存为空 放弃更新 直接返回
            return;
        }
        //获取到PageVO，以及其中的List<CommentVO>
        CursorPageVO<CommentVO> cursorPageVO = (CursorPageVO<CommentVO>) cachePage;
        List<CommentVO> commentVOList = cursorPageVO.getList();

        /**
         * 极其重要 一定要加 这个判断绝对不能省略
         * 否则会造成读取Redis时抛出空指针异常 造成毒药消息 无限向数据库写入
         */
        if(commentVOList == null) commentVOList = new ArrayList<>();

        if("NEW".equals(sortType)){
            //此为必须更新的情况，先将此论评插入到首位，再判断是否应该提出队尾评论
            commentVOList.add(0,commentVO);      //把新评论插入到首位
            if(commentVOList.size() > 10) commentVOList.remove(commentVOList.size() - 1); //页面已满，踢出最后一个数据

            //把修改完后的List塞回PageVO里-
            cursorPageVO.setList(commentVOList);
            //更新Redis,TTL更新为每个首页最初的十分钟
            redisTemplate.opsForValue().set(cacheKey,cursorPageVO,10,TimeUnit.MINUTES);

        }
        else if("HOT".equals(sortType)){
            //先找到新评论可以被插入的位置
            int index = commentVOList.size() - 1;
            int insertIndex = -1;        //此为新评论最终可被插入的位置，-1代表只可能被插入到队尾 需要判断当前页面是否已满
            for(;index >= 0; index--){
                //逐个比较点赞数 并且insertIndex跟随在index之后
                if(commentVOList.get(index).getLikes() > 0){
                    break;
                }
                insertIndex = index;
            }
            /**
             * 到这里有两种情况：
             * 1.insertIndex = -1 代表这新评论只可能被插到队尾 需要判断当前页面是否已满来确定应否插入
             * 2.insertIndex != -1 则需将其插入相应位置 并且要判断当前页面是否已满来决定是否要将原队尾评论踢出
             */
            if(insertIndex == -1){
                if(commentVOList.size() < 10){
                    //新评论插入到队尾
                    commentVOList.add(commentVO);
                    cursorPageVO.setList(commentVOList);
                    redisTemplate.opsForValue().set(cacheKey,cursorPageVO,10,TimeUnit.MINUTES);
                }
                //走到这里，说明不能插入且页面已满，不做任何操作 到此结束
            }
            else{
                //将insertIndex后的评论后移一位，将新评论插入
                commentVOList.add(insertIndex,commentVO);
                //判断队伍是否已满，决定是否要移出原队尾评论
                if(commentVOList.size() > 10){
                    //队伍已满，移出队尾
                    commentVOList.remove(commentVOList.size() - 1);
                }
                cursorPageVO.setList(commentVOList);
                redisTemplate.opsForValue().set(cacheKey,cursorPageVO,10,TimeUnit.MINUTES);
            }

        }
        //按理说这一步是不可能触发的
        else throw new BizException(BizCodeEnum.ILLEGAL_SORT_TYPE);

    }

    private CommentVO parseToCommentVO(Comment comment,UserVO userInfo){

        CommentVO commentVO = new CommentVO();
        commentVO.setLikedByMe(false);
        commentVO.setLikes(0);
        commentVO.setContent(comment.getContent());
        commentVO.setId(comment.getId());
        commentVO.setReplyList(null);
        commentVO.setCreateTime(comment.getCreateTime().getTime());
        commentVO.setUserInfo(userInfo);

        return commentVO;
    }
}
