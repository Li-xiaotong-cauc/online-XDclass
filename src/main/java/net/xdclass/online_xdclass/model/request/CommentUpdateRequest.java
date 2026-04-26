package net.xdclass.online_xdclass.model.request;

/**
 * 此DTO主要用于作对评论实体的操作请求
 * 包括点赞、删除以及编辑
 * 其中点赞需要做登录鉴权 删和改还需要做严格的身份验证
 */
public class CommentUpdateRequest {

    private String content;

    private Long commentId;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }
}
