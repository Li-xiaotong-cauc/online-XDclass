package net.xdclass.online_xdclass.service.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import net.xdclass.online_xdclass.DO.CommentLikeDo;
import net.xdclass.online_xdclass.enums.BizCodeEnum;
import net.xdclass.online_xdclass.enums.CommentSortEnum;
import net.xdclass.online_xdclass.exception.BizException;
import net.xdclass.online_xdclass.repository.mapper.CommentMapper;
import net.xdclass.online_xdclass.repository.mapper.UserMapper;
import net.xdclass.online_xdclass.message.comment.CommentLikeMessage;
import net.xdclass.online_xdclass.message.comment.CommentPubMessage;
import net.xdclass.online_xdclass.message.config.RabbitMQConfig;
import net.xdclass.online_xdclass.model.entity.Comment;
import net.xdclass.online_xdclass.model.request.CommentPublishRequest;
import net.xdclass.online_xdclass.model.request.CommentQueryRequest;
import net.xdclass.online_xdclass.model.request.ToggleLikeRequest;
import net.xdclass.online_xdclass.service.CommentService;
import net.xdclass.online_xdclass.vo.CommentVO;
import net.xdclass.online_xdclass.vo.CursorPageVO;
import net.xdclass.online_xdclass.vo.UserVO;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.StringRedisConnection;
import org.springframework.data.redis.core.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Service
public class CommentServiceImpl implements CommentService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private RedisTemplate redisTemplate;

    @Override
    public CommentVO publish(CommentPublishRequest request, HttpServletRequest servletRequest) {

        //TODO 解包请求 验证视频是否存在 父节点是否存在 或交由AOP处理
        Integer videoId = request.getVideoId();
        String content = request.getContent();
        Long parentId = request.getParentId();
        Integer userId = (Integer) servletRequest.getAttribute("user_id");
        //组装用户信息
        UserVO userVO = new UserVO();
        userVO.setUserName((String) servletRequest.getAttribute("name"));
        userVO.setAvatarUrl((String) servletRequest.getAttribute("head_img"));
        userVO.setId(userId);
        //组装VO类，直接返回给前端
        CommentVO commentVO = new CommentVO();
        commentVO.setContent(content);
        commentVO.setLikes(0);
        commentVO.setCreateTime(new Date().getTime());
        commentVO.setUserInfo(userVO);
        commentVO.setReplyList(null);
        commentVO.setLikedByMe(false);

        //引入MQ削峰 防止数据库被大量请求打爆
        //此实体类可用于直接发送消息
        Comment requestComment = parseToEntity(request,userId);
        CommentPubMessage commentPubMessage = new CommentPubMessage(requestComment,userVO);

        String routingKey = "comment.pub."+videoId+"."+parentId;
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.COMMENT_PUB_EXCHANGE,
                routingKey,
                commentPubMessage
        );

        //让消费者去监听队列、完成缓存更新和落库的操作

        return commentVO;
    }

    @Override
    public void saveCommentToDb(Comment comment){
        //TODO 更多的验证
        commentMapper.save(comment);
    }



    private Comment parseToEntity(CommentPublishRequest request,Integer userId){

        Comment commentEntity = new Comment();

        //先解包请求 写入关键属性
        commentEntity.setVideoId(request.getVideoId());
        commentEntity.setParentId(request.getParentId());
        commentEntity.setContent(request.getContent());
        //剩余属性按默认填充
        commentEntity.setStatus(0);  //新评论的默认状态是正常可读（0）
        commentEntity.setUserId(userId);
        commentEntity.setLikes(0);  //点赞数默认为零
        commentEntity.setCreateTime(new Date());
        commentEntity.setUpdateTime(new Date());

        //若此评论是一则回复 父评论和根节点的信息需要先获取父评论对象
        if(request.getParentId() != null && request.getParentId() != 0){
            Comment parentComment = commentMapper.findCommentById(request.getParentId());
            //检查父评论是否不存在或被删除、屏蔽
            if(parentComment == null || parentComment.getStatus() != 0){
                throw new BizException(BizCodeEnum.COMMENT_NOT_EXIST);
            }
            //需要判断父评论是否也是一则回复，若不是 不可直接取其rootId赋值
            commentEntity.setRootId(parentComment.getRootId() == 0 ? parentComment.getId() : parentComment.getRootId());
            commentEntity.setReplyToUid(parentComment.getUserId());
        }
        else{
            commentEntity.setRootId(0L);   //将rootId与replyToUid设为0表示此评论是视频评论
            commentEntity.setReplyToUid(0);
        }

        return commentEntity;
    }


    /**
     * 读接口的锁管理 用Caffeine来管理一个Map型的锁容器
     */
    private final Cache<String, ReentrantLock> lockManager = Caffeine.newBuilder()
            // 最多维护 10000 把锁。即使被恶意攻击，十几万个毫无规律的 Key 打过来，内存也不会爆
            .maximumSize(10_000)
            // 最后一次访问后 15 分钟销毁。
            // Redis 的 TTL 是 10 分钟，锁的寿命比它长一点
            .expireAfterAccess(15, TimeUnit.MINUTES)
            .build();

    /**
     * Controller层真正调用的方法，再此检查缓存 miss后再调用listCommentOrderBySortType方法 并进行缓存回填
     * 需要做加锁逻辑 使用细粒度的锁 粒度与cacheKey保持一致
     * @param request 查看评论传递的DTO，包含videoId、rootId
     * @param servletRequest 网络请求 请求头里含有token 可以被拦截器拦截并解析出userId
     * @return CursorPageVO实例，为页面展示的实体
     */
    @Override
    public CursorPageVO<CommentVO> listCommentWithCache(CommentQueryRequest request, HttpServletRequest servletRequest) {



        Integer videoId = request.getVideoId();
        Integer userId = (Integer) servletRequest.getAttribute("user_id");
        Long rootId = request.getRootId();
        String cursor = request.getCursor();
        String sortType = request.getSortType().name();  //request.getSortType()拿到的是一个枚举类
        //判断是否是第一页
        boolean isFirstPage = (cursor == null || cursor.isEmpty());
        String actualCursor = isFirstPage ? "Long.MAX_VALUE" : cursor;

        String cacheKey = String.format("comment_page:video:%s:rootId:%s:sortType:%s:cursor:%s",
                videoId,rootId,sortType,actualCursor);

        //查询缓存，miss则开始争夺锁
        Object cacheObj = redisTemplate.opsForValue().get(cacheKey); //这里用的是RedisTemplate-
        if(cacheObj != null){

            CursorPageVO<CommentVO> pageVO = (CursorPageVO<CommentVO>) cacheObj;
            enrichLikeStatus(pageVO.getList(),userId);

            return pageVO;
        }

        ReentrantLock lock = lockManager.get(cacheKey,key -> new ReentrantLock());

        int retry = 0;

        while(retry < 10) {

            if (lock != null && lock.tryLock()) {

                try {
                    //锁内逻辑： Double check, miss后，调用listCommentOrderBySortType方法获得信息 回填缓存
                    cacheObj = redisTemplate.opsForValue().get(cacheKey); //这里用的是StringRedisTemplate-
                    if(cacheObj != null){

                        CursorPageVO<CommentVO> pageVO = (CursorPageVO<CommentVO>) cacheObj;
                        enrichLikeStatus(pageVO.getList(),userId);

                        return pageVO;
                    }

                    //cache miss 开始查询数据库
                    CursorPageVO<CommentVO> dbData = this.listCommentOrderBySortType(request, servletRequest);

                    //第一页的内容通常是访问量最高的，在此赋予较长的TTL
                    int TTL = "Long.MAX_VALUE".equals(actualCursor) ? 10 : 3;

                    enrichLikeStatus(dbData.getList(),-1);     //把数据洗成默认值
                    redisTemplate.opsForValue().set(cacheKey,dbData,TTL,TimeUnit.MINUTES); //回填缓存

                    enrichLikeStatus(dbData.getList(),userId);    //把数据值洗回来

                    return dbData;

                } finally {
                    //释放锁
                    lock.unlock();
                }
            }
            //根据retry次数做指数退避 最大尝试次数10次
            //未抢到锁的线程在此进行指数退避，最大重试次数十次，超时则由前端报告服务繁忙
            long jitter = (long)(Math.random() * 20);         //设置抖动时间 防止惊群
            long waitMillis = Math.min(500, (1L << retry) * 20 + jitter);
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(waitMillis));
            retry++;
            //休眠结束后立马检查缓存
            cacheObj = redisTemplate.opsForValue().get(cacheKey); //这里用的是StringRedisTemplate-
            if(cacheObj != null){

                CursorPageVO<CommentVO> pageVO = (CursorPageVO<CommentVO>) cacheObj;
                enrichLikeStatus(pageVO.getList(),userId);

                return pageVO;
            }

        }
        //超过最大尝试次数未获得数据 降级返回或者提示服务繁忙
        throw new BizException(BizCodeEnum.SERVICE_BUSY);
    }

    /**
     * cache miss 后 调用此方法访问数据库
     * @param request 查看评论传递的DTO，包含videoId、rootId
     * @param servletRequest 网络请求 请求头里含有token 可以被拦截器拦截并解析出userId
     * @return CursorPageVO实例，为页面展示的实体
     */
    public CursorPageVO<CommentVO> listCommentOrderBySortType(CommentQueryRequest request, HttpServletRequest servletRequest){

        //从Http请求中，拿到当前用户id 主要用于判断有哪些评论已被当前用户点赞过 如果当前用户未登录会返回null 后续的likedByMe统一填充为false
        Integer userId = (Integer) servletRequest.getAttribute("user_id");
        //解包DTO，拿到所需的参数
        Integer videoId = request.getVideoId();
        Long rootId = request.getRootId();
        CommentSortEnum sortType;
        if(rootId == null || rootId == 0L){     //如果rootId为0 说明是查看视频评论 需要根据DTO中指定的排序方式排序
            sortType = request.getSortType();
        }
        else{
            //如果rootId不为0，说明是查看回复列表 默认按照时间排序
            sortType = CommentSortEnum.NEW;
        }

        //上次分页最后的最后一个游标，用Base64编码，根据不同的排序规则做不同的使用
        String rawCursor = request.getCursor();

        Integer pageSize = request.getPageSize();

        //获取到评论列表
        List<Comment> commentList = new ArrayList<>();

        if(sortType == CommentSortEnum.NEW){
            //检查游标是否为空（第一页）
             Long lastId = (rawCursor == null || rawCursor.trim().isEmpty())
                     ? Long.MAX_VALUE
                     : Long.parseLong(rawCursor);

             commentList = commentMapper.queryOrderByTime(videoId, rootId,lastId,pageSize);
        }
        else if (sortType == CommentSortEnum.HOT) {

            Integer lastLikes = null;
            Long lastId = null;

            //只有在非第一页（游标不为空）时，才去解码
            if (rawCursor != null && !rawCursor.trim().isEmpty()) {
                try {
                    //UTF-8 字符集
                    String decodedString = new String(Base64.getDecoder().decode(rawCursor), StandardCharsets.UTF_8);
                    String[] parts = decodedString.split("_");
                    if (parts.length == 2) {
                        lastLikes = Integer.parseInt(parts[0]);
                        lastId = Long.parseLong(parts[1]);
                    }
                } catch (IllegalArgumentException e) {
                    //如果前端一串非 Base64 的乱码，直接拦截并抛出业务异常
                    throw new BizException(BizCodeEnum.ILLEGAL_CURSOR_FORMAT);
                }
            }

            //调用 Mapper 层按热度排序接口
            commentList = commentMapper.queryOrderByHeat(videoId, rootId, lastLikes, lastId, pageSize);

        } else{
            //前端传来了非法的排序规则 抛出异常
            throw new BizException(BizCodeEnum.ILLEGAL_SORT_TYPE);
        }

        if (commentList == null || commentList.isEmpty()) {
            //直接返回空 防止后续业务抛出NullPointerException
            return new CursorPageVO<>();
        }

        //收集起评论列表的id，用来查找哪些是被当前用户点赞过的
        List<Long> commentIds = new ArrayList<>();
        for(Comment comment:commentList){
            commentIds.add(comment.getId());
        }
        /**
         * 只有用户已登录，才需要判断哪些评论已被点赞，否则直接为空
         */
        List<Long> likedIds = this.getLikedCommentIds(userId,commentIds);


        //收集评论的用户id,用HashSet自动去重
        Set<Integer> userIds = new HashSet<>();
        for(Comment comment : commentList){
            userIds.add(comment.getUserId());
        }

        List<UserVO> userVOList = userMapper.getUserInfoByIds(userIds);

        //把 List 转成极速 Map 和 Set
        Map<Integer, UserVO> userMap = userVOList.stream()
                .collect(Collectors.toMap(UserVO::getId, vo -> vo));
        Set<Long> likedSet = likedIds != null ? new HashSet<>(likedIds) : null;

        //启动转换工厂
        List<CommentVO> finalVOList = commentList.stream()
                .map(comment -> parseToCommentVO(comment, likedSet, userMap))
                .collect(Collectors.toList());



        return this.parseToPageVO(finalVOList,pageSize,sortType);
    }

    /**
     * 批量获取当前用户对指定评论列表的点赞状态 先尝试从Redis获取 miss的部分读数据库->回填Redis
     * @param userId 当前登录用户ID（可为null）
     * @param commentIds 评论ID列表-
     * @return 已被该用户点赞的评论ID集合-
     */
    private List<Long> getLikedCommentIds(Integer userId, List<Long> commentIds) {
        List<Long> likedIds = new ArrayList<>();

        //没登录，或者压根没有评论，直接返回空集合
        if (userId == null || commentIds == null || commentIds.isEmpty()) {
            return likedIds;
        }

        //Pipeline 批量查 Redis
        List<Object> redisResults = stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            StringRedisConnection stringRedisConn = (StringRedisConnection) connection;
            for (Long commentId : commentIds) {
                stringRedisConn.hGet("comment_like_status:" + commentId, String.valueOf(userId));
            }
            // 框架硬性要求，必须返回 null
            return null;
        });

        //分拣
        List<Long> missCachedComment = new ArrayList<>();
        for (int i = 0; i < commentIds.size(); i++) {
            Object cacheStatus = redisResults.get(i);
            Long currentId = commentIds.get(i);

            if (cacheStatus == null) {
                // Redis里没有，记录下来，稍后去查库
                missCachedComment.add(currentId);
            } else if ("1".equals(cacheStatus.toString())) {
                // Redis里有且为 1，确认点赞
                likedIds.add(currentId);
            }
        }

        //数据库兜底
        if (!missCachedComment.isEmpty()) {
            List<Long> dbResults = commentMapper.selectLikedIds(userId, missCachedComment);
            likedIds.addAll(dbResults);

            //使用Redis Pipeline把 cache miss 的状态回填到Redis 防止多次刷新 所有miss的请求全部打到数据库
            /**
             * 在 cache miss 的所有评论missCachedComment中：
             *      1.已点赞过的评论 = dbResults中的评论集合
             *      2.未点赞的评论 = missCachedComment - dbResult 得到的集合
             */
            stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                StringRedisConnection stringRedisConn = (StringRedisConnection) connection;

                for (Long missedId : missCachedComment) {
                    String hashKey = "comment_like_status:" + missedId;

                    //如果在 dbResults 里，说明点过赞，存 "1"；否则存 "0"
                    String statusToCache = dbResults.contains(missedId) ? "1" : "0";

                    stringRedisConn.hSet(hashKey, String.valueOf(userId), statusToCache);
                    //只要被查询过，这批数据的 TTL 就重置为 24 小时
                    //TODO 应该加上抖动时间
                    stringRedisConn.expire(hashKey, 24 * 60 * 60);
                }
                return null;
            });
        }

        return likedIds;
    }

    /**
     * 重新对公共缓存中受污染的数据进行清洗 针对每个用户 各个VO的likedByMe属性都应该是不同的，需要到Redis查询染色
     * @param commentList pageVO中的 commentVO列表
     * @param userId  当前用户的ID，若未登录 此值为空 并且应将likedByMe属性全部置为false
     */
    private void enrichLikeStatus(List<CommentVO> commentList, Integer userId) {

        if (userId == null) {
            //游客访问 直接按默认值返回
            return;
        }


        if (commentList == null || commentList.isEmpty()) {
            return;
        }

        //提取当前页所有的评论 ID
        List<Long> commentIds = commentList.stream()
                .map(CommentVO::getId)
                .collect(Collectors.toList());

        //userId == -1代表大清洗，把所有的likedByMe改成false
        if(userId == -1){

            for(CommentVO commentVO:commentList){
                commentVO.setLikedByMe(false);
            }

            return;

        }

//        //Redis Pipeline 批量查询
//        List<Object> pipelineResults = redisTemplate.executePipelined(new SessionCallback<Object>() {
//            @Override
//            public Object execute(RedisOperations operations) throws DataAccessException {
//                for (Long cid : commentIds) {
//                    operations.opsForHash().get("comment_like_status:" + cid, String.valueOf(userId));
//                }
//                return null; // 必须返回 null，Pipeline 会自动把结果装进 pipelineResults
//            }
//        });
//
//        //组装已点赞的 ID 集合 (O(1) 查找准备)
//        Set<Long> likedCommentIds = new HashSet<>();
//        for (int i = 0; i < commentIds.size(); i++) {
//            Object val = pipelineResults.get(i);
//            if (val != null && "1".equals(val.toString())) {
//                likedCommentIds.add(commentIds.get(i));
//            }
//        }

        Set<Long> likedCommentIds = new HashSet<>(this.getLikedCommentIds(userId,commentIds));

        //最终染色：只有登录用户才走到这里，把点过赞的标红
        for (CommentVO vo : commentList) {
            vo.setLikedByMe(likedCommentIds.contains(vo.getId()));
        }
    }

    /**
     * 将Comment实体类包装成CommentVO类，以供前端展示
     * @param comment 评论实体类
     * @param likedIds 当前用户在当前页面已点赞的评论的Id集合-
     * @param users 以userId为key，userVO为value的Map结构，userVO只包含用户名和用户头像
     * @return CommentVO实体类，做评论实体的包装展示
     */
    private CommentVO parseToCommentVO(Comment comment, Set<Long> likedIds, Map<Integer,UserVO> users){
        CommentVO commentVO = new CommentVO();
        Integer userId = comment.getUserId();

        commentVO.setId(comment.getId());
        commentVO.setContent(comment.getContent());
        commentVO.setLikes(comment.getLikes());
        commentVO.setCreateTime(comment.getCreateTime().getTime());

        // 填充发布者基本信息
        commentVO.setUserInfo(users.get(userId));
        // replyList 懒加载
        commentVO.setReplyList(null);


        commentVO.setLikedByMe(likedIds != null && likedIds.contains(comment.getId()));

        return commentVO;
    }

    /**
     * 返回页面展示类，包含多个CommentVO实体类 以及当前分页的游标（第一页时为Long.MAX_VALUE） 方便前端展示与发起下一页的展示请求
     * @param commentVOList CommentVO实体类的列表，具体长度要看pageSize
     * @param pageSize  当前分页的长度（包含几个CommentVO）
     * @param sortType  排序规则，枚举类 主要有按时间和按热度排序
     * @return 带当前分页游标的页面展示类CursorPageVO-
     */
    private CursorPageVO<CommentVO> parseToPageVO(List<CommentVO> commentVOList, Integer pageSize, CommentSortEnum sortType) {
        CursorPageVO<CommentVO> cursorPageVO = new CursorPageVO<>();

        //空数据直接断后，不解释
        if (commentVOList == null || commentVOList.isEmpty()) {
            cursorPageVO.setList(Collections.emptyList());
            cursorPageVO.setHasMore(false);
            cursorPageVO.setNextCursor(null);
            return cursorPageVO;
        }

        //判断 hasMore (N+1 逻辑的核心)
        // 只有当查询出来的结果比前端要求的 pageSize 还要多时，才说明有下一页
        boolean hasMore = commentVOList.size() > pageSize;
        cursorPageVO.setHasMore(hasMore);

        //处理“探针”数据
        if (hasMore) {
            // 既然有下一页，就把多查出来的那第 (pageSize+1) 条记录移除，不返回给前端
            commentVOList.remove(commentVOList.size() - 1);
        }

        // 此时的 list 长度已经缩减到了标准的 pageSize
        cursorPageVO.setList(commentVOList);

        //只有在确定有下一页的情况下，才生成游标
        if (hasMore) {
            // 拿当前列表的真正最后一条作为基准
            CommentVO lastComment = commentVOList.get(commentVOList.size() - 1);
            String rawNext;
            if (sortType == CommentSortEnum.NEW) {
                rawNext = String.valueOf(lastComment.getId());
            } else {
                rawNext = lastComment.getLikes() + "_" + lastComment.getId();
            }

            // 使用 getUrlEncoder，防止 Base64 里的 '/' 或 '+' 导致 Key 在某些场景下解析异常
            String nextCursor = Base64.getUrlEncoder().encodeToString(rawNext.getBytes(StandardCharsets.UTF_8));
            cursorPageVO.setNextCursor(nextCursor);
        } else {
            // 没下一页了，游标给 null，前端看到后就不会再发请求
            cursorPageVO.setNextCursor(null);
        }

        return cursorPageVO;
    }



    private int updateLikes(CommentLikeMessage message, Integer affectedRows) {
        Integer action = message.getStatus();
        Long commentId = message.getCommentId();

        // 1. 优先拦截非法的 action 参数
        if (action != 0 && action != 1) {
            throw new BizException(BizCodeEnum.ILLEGAL_TOGGLE_LIKE_ACTION);
        }

        // 2. 场景一：无事发生（重复操作）
        if (affectedRows == 0) {
            // 原来是1传了1，或者原来是0传了0，状态没变，总数不更新
            return 0;
            //TODO 替换成什么都不做
        }

        // 3. 场景二：纯新增记录（数据库以前没这个人）
        if (affectedRows == 1) {
            if (action == 1) {
                // 正常逻辑：第一次点赞，总数 +1
                return commentMapper.incrementLikes(commentId);
                //TODO 替换成什么都不做
            } else {
                // 防线拦截:没点过赞，却发来了取消请求。
                // 虽然底层插入了一条 status=0 的数据，但总赞数绝对不能 -1！
                // 咱们假装什么都没发生，直接 return 0。
                return 0;
                //TODO 替换成什么都不做
            }
        }

        // 4. 场景三：状态真正发生了翻转（触发了 ON DUPLICATE 的 UPDATE）
        if (affectedRows == 2) {
            if (action == 1) {
                // 以前取消了，现在重新点赞，总数 +1
                return commentMapper.incrementLikes(commentId);
                //TODO 替换成什么都不做
            } else {
                // 以前点赞了，现在取消点赞，总数 -1
                return commentMapper.decrementLikes(commentId);
                //TODO 替换成什么都不做
            }
        }

        // 5. 兜底异常：如果 MySQL 返回了 0,1,2 之外的鬼东西
        throw new BizException(BizCodeEnum.ILLEGAL_AFFECTED_ROWS);
    }

    /**
     * 消费者真正调用的方法
     * @param message MQ传递来的消息体，包含所有字段
     * @return 1.affectedRows为comment_like表中记录在修改后受影响的行数 只返回0、1或2
     *         2.updateLikes方法最后返回的值为video_comment的likes字段修改后受影响的值
     */
    @Override
    @Transactional
    public int consumerToggle(CommentLikeMessage message){

        Long commentId = message.getCommentId();
        Integer userId = (Integer) message.getUserId();
        Integer action = message.getStatus();

        CommentLikeDo commentLikeDo = new CommentLikeDo();
        commentLikeDo.setUserId(userId);
        commentLikeDo.setCommentId(commentId);
        commentLikeDo.setStatus(action);

        int affectedRows = commentMapper.toggleLike(commentLikeDo);

        return this.updateLikes(message, affectedRows);
    }

    /**
     * controller层真正调用的方法，主要承担中转站
     * @param request 请求DTO，包含commentId与action
     * @param servletRequest HTTP请求 防止前端发来的请求被篡改 主要从这里获取到user_id
     * @return 成功与否
     */
    @Override
    public int toggleLike(ToggleLikeRequest request, HttpServletRequest servletRequest) {

        if(request == null) throw new BizException(BizCodeEnum.NULL_REQUEST_ERROR);

        if(request.getAction() != 0 && request.getAction() != 1){
            //非法的请求信息 直接抛出异常
            throw new BizException(BizCodeEnum.ILLEGAL_TOGGLE_LIKE_ACTION);
        }
        if(request.getCommentId() < 1){
            //非法的评论id，直接抛出异常
            throw new BizException(BizCodeEnum.COMMENT_NOT_EXIST);
        }

        //每个评论拥有自己独立的一个 Hash 桶
        String hashKey = "comment_like_status:" + request.getCommentId();
        // Field 只需要存 userId 即可
        String fieldKey = String.valueOf(servletRequest.getAttribute("user_id"));

        Object obj = stringRedisTemplate.opsForHash().get(hashKey, fieldKey);
        Integer cacheAction = obj != null ? Integer.parseInt(obj.toString()) : null;

        //拿到缓存中的action，先检查一下是否为重复操作
        if(cacheAction != null){
            if(cacheAction.equals(request.getAction())){
                //判定为重复操作 直接返回操作成功 但实际并不执行接下来的操作
                //return 1;
                return 0;
            }
        }
        //cache miss 或者判定不为重复的无意义操作 可以进行接下来的业务（乐观策略）
        Integer userId = (Integer) servletRequest.getAttribute("user_id");
        Long commentId = request.getCommentId();
        Integer action = request.getAction();

        stringRedisTemplate.opsForHash().put(hashKey,fieldKey,String.valueOf(action));  //先向Redis中存入用户的action，配合检查重复操作以及消费者的最终一致性校验
        stringRedisTemplate.expire(hashKey, 24, TimeUnit.MINUTES);    //设置过期时间为24分钟
        //打包message，发送给MQ
        CommentLikeMessage commentLikeMessage = this.parseToCommentMsg(commentId, userId, action);
        //TODO 将包装好的message发送给MQ 这里还要保证消息能准确传达 需要开启手动确认 如果消息没能发送至broker 需要重置Redis Hash中的value
        String routingKey = "comment.like."+commentId;
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.COMMENT_LIKE_SYNC_EXCHANGE,
                routingKey,
                commentLikeMessage);

        //以上业务没有出现异常 可以返回操作成功的通知 绝对不能异步执行
        return 1;
    }

    //引入MQ时要用到的妙妙工具 将DTO解包 包装成message
    private CommentLikeMessage parseToCommentMsg(Long commentId,Integer userId,Integer action){

        CommentLikeMessage commentLikeMessage = new CommentLikeMessage();

        commentLikeMessage.setUserId(userId);
        commentLikeMessage.setCommentId(commentId);
        //status为1代表已点赞，反之代表取消点赞，action是切换状态的动作，逻辑一致
        commentLikeMessage.setStatus(action);
        //TODO 创建时间需要检查 此处待定
        commentLikeMessage.setCreateTime(new Date());
        commentLikeMessage.setUpdateTime(new Date());

        return commentLikeMessage;
    }
}
