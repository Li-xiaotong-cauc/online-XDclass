package net.xdclass.online_xdclass.model.request;

/**
 * 此类作为评论发布的DTO类，发布评论的接口必须接收此DTO
 */
public class CommentPublishRequest {

    /**
     * 此属性是绑定评论与视频的关键 任何评论都不能脱离视频独立存在 不能为空
     */
    private Integer videoId;
    /**
     * 评论的内容 NotNull
     */
    private String content;

    /**
     * 父评论ID 支持对某个评论进行回复盖楼
     * 如果只针对视频本身评论 则不需要此属性 传入0或null
     */
    private Long parentId;

    public Integer getVideoId() {
        return videoId;
    }

    public void setVideoId(Integer videoId) {
        this.videoId = videoId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }
}
