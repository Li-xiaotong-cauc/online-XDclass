package net.xdclass.online_xdclass.vo;

import java.util.Date;
import java.util.List;

/**
 * 专为前端展示定制的视图对象
 * 屏蔽了底层数据库结构，只包含前端UI渲染所需的数据
 */
public class CommentVO {


    private Long id; // 评论本身 ID

    private String content; // 评论内容

    private Integer likes; // 点赞数

    private Long createTime;


    private UserVO userInfo; // 包含 nickname 和 avatarUrl 的对象


    private List<CommentVO> replyList;


    private Boolean isLikedByMe;  //判断此评论是否已被当前用户点赞过

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getLikes() {
        return likes;
    }

    public void setLikes(Integer likes) {
        this.likes = likes;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Long createTime) {
        this.createTime = createTime;
    }

    public UserVO getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(UserVO userInfo) {
        this.userInfo = userInfo;
    }

    public List<CommentVO> getReplyList() {
        return replyList;
    }

    public void setReplyList(List<CommentVO> replyList) {
        this.replyList = replyList;
    }

    public Boolean getLikedByMe() {
        return isLikedByMe;
    }

    public void setLikedByMe(Boolean likedByMe) {
        isLikedByMe = likedByMe;
    }
}
