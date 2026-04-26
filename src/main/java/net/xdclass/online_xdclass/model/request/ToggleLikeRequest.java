package net.xdclass.online_xdclass.model.request;

public class ToggleLikeRequest {

    private Long commentId;

    private Integer action;

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }

    public Integer getAction() {
        return action;
    }

    public void setAction(Integer action) {
        this.action = action;
    }
}
