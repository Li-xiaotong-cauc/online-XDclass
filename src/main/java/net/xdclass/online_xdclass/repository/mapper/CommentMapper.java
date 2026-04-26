package net.xdclass.online_xdclass.repository.mapper;

import net.xdclass.online_xdclass.DO.CommentLikeDo;
import net.xdclass.online_xdclass.message.comment.CommentLikeMessage;
import net.xdclass.online_xdclass.model.entity.Comment;
import net.xdclass.online_xdclass.vo.CommentVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentMapper {

    Comment findCommentById(@Param("comment_id") Long commentId);

    int save(Comment comment);

    List<Comment> queryOrderByTime(@Param("video_id") Integer videoId, @Param("root_id") Long rootId,
                                   @Param("cursor") Long cursor,@Param("page_size") Integer pageSize);

    List<Long> selectLikedIds(@Param("user_id") Integer userId,@Param("comment_ids") List<Long> ids);

    List<Comment> queryOrderByHeat(@Param("video_id") Integer videoId,@Param("root_id") Long rootId,
                                   @Param("last_like") Integer lastLike,@Param("last_id") Long lastId,
                                   @Param("page_size") Integer pageSize);

    int toggleLike(@Param("comment_like_do")CommentLikeDo commentLikeDo);

    int incrementLikes(@Param("comment_id") Long commentId);

    int decrementLikes(@Param("comment_id") Long commentId);

}
