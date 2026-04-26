package net.xdclass.online_xdclass.service;

import net.xdclass.online_xdclass.message.comment.CommentLikeMessage;
import net.xdclass.online_xdclass.model.entity.Comment;
import net.xdclass.online_xdclass.model.request.CommentPublishRequest;
import net.xdclass.online_xdclass.model.request.CommentQueryRequest;
import net.xdclass.online_xdclass.model.request.ToggleLikeRequest;
import net.xdclass.online_xdclass.vo.CommentVO;
import net.xdclass.online_xdclass.vo.CursorPageVO;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

public interface CommentService {

    CommentVO publish(CommentPublishRequest request, HttpServletRequest servletRequest);

    CursorPageVO<CommentVO> listCommentOrderBySortType(CommentQueryRequest request, HttpServletRequest servletRequest);

    int toggleLike(ToggleLikeRequest request, HttpServletRequest servletRequest);

    int consumerToggle(CommentLikeMessage message);

    CursorPageVO<CommentVO> listCommentWithCache(CommentQueryRequest request, HttpServletRequest servletRequest);

    void saveCommentToDb(Comment comment);


}
