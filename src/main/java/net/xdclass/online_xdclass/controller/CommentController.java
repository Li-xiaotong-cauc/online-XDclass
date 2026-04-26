package net.xdclass.online_xdclass.controller;

import net.xdclass.online_xdclass.annotations.LoginOptional;
import net.xdclass.online_xdclass.model.request.CommentUpdateRequest;
import net.xdclass.online_xdclass.model.request.CommentPublishRequest;
import net.xdclass.online_xdclass.model.request.CommentQueryRequest;
import net.xdclass.online_xdclass.model.request.ToggleLikeRequest;
import net.xdclass.online_xdclass.service.CommentService;
import net.xdclass.online_xdclass.util.JsonData;
import net.xdclass.online_xdclass.vo.CommentVO;
import net.xdclass.online_xdclass.vo.CursorPageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * 该Controller下除了两个查看评论的Get请求，都应做严格的鉴权和身份验证
 */
@RestController
@RequestMapping("api/v1/pri/comment")
public class CommentController {

    @Autowired
    private CommentService commentService;

    //后续的评论业务 包含评论 回复 点赞等

    //发布评论
    @PostMapping("publish")
    public JsonData publishComment(@RequestBody CommentPublishRequest request, HttpServletRequest servletRequest){

        CommentVO presentCommentVO = commentService.publish(request, servletRequest);

        return JsonData.buildSuccess(presentCommentVO,"发布成功");
    }

    //点赞与取消点赞 状态翻转
    @PostMapping("toggle_like")
    public JsonData toggleLike(@RequestBody ToggleLikeRequest request, HttpServletRequest servletRequest){

        //插入一条点赞记录 userId设定为当前用户 status设定为1
        //返回的是受影响的行数 若返回1 则说明触发了insert（插入了新数据）则likes应+-1，若返回2，则说明触发了update，likes应该+-1，若返回0 则未受影响 like不变
        //在此方法中内嵌了updateLikes方法 只会返回1或者0
        int affectedRows = commentService.toggleLike(request, servletRequest);

        return affectedRows == 1 ? JsonData.buildSuccess("操作成功") : JsonData.buildError("重复操作");
    }

    //按时间排序 查看评论
    //查询评论的接口可以不用登录 无需鉴权
    @GetMapping("query_order_by_time")
    @LoginOptional
    public JsonData queryOrderByTime(CommentQueryRequest request, HttpServletRequest servletRequest){

        CursorPageVO<CommentVO> pageVO = commentService.listCommentWithCache(request, servletRequest);

        return JsonData.buildSuccess(pageVO,"评论获取成功");
    }

    @GetMapping("query_order_by_likes")
    @LoginOptional
    public JsonData queryOrderByLikes(CommentQueryRequest request,HttpServletRequest servletRequest){

        CursorPageVO<CommentVO> pageVO = commentService.listCommentWithCache(request, servletRequest);

        return JsonData.buildSuccess(pageVO,"评论获取成功");
    }

    //TODO 删除评论
    /**
     * 删除和编辑的借楼必须做严格的鉴权和身份验证
     */
    @DeleteMapping("delete/{commentId}")
    public JsonData delete(@PathVariable("commentId") Long commentId){

        System.out.println("请求删除视频："+commentId);

        return null;
    }


}
