package net.xdclass.online_xdclass.model.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 在评论的业务场景下很少出现直接提供搜索接口的
 * 建立联合索引的主要目的是为了适配不同的排序方式，如按发布日期、按点赞数
 */
public class Comment implements Serializable {

    //评论本身的id，作为唯一索引 -聚簇索引
    private Long id;

    //评论的状态：0 正常可见   1 已被发布者删除  2 因违规被屏蔽
    private Integer status;

    /**
     * 关联的视频id，必须非空 所有评论不得脱离视频实体单独存在
     */
    private Integer videoId;

    //发布评论者的id,必须非空，任何评论不得脱离用户实体单独存在
    private Integer userId;

    /**
     * 根节点id，作为双层扁平化以及后续联合索引的基础
     * 直接指向根节点的id，如果节点为针对某一评论的回复 所有此类节点的rootId都指向父评论的id 如果当前评论是针对视频本身的 rootId设定为0
     * 建立联合索引时不用关注各个节点间的关系 只需要根据根节点id查找 不会出现嵌套存在
     * 支持级联删除 当根节点消失 所有子节点也会消失：视频下架->所有评论消失  评论删除->所有回复消失
     */
    private Long rootId;

    /**
     * 指向当前评论的父评论节点，方便定位  如果当前评论是针对视频本身的 parentId设定为0
     */
    private Long parentId;

    //回复的userId，方便展示关联关系 若当前评论是针对视频本身的 则将此值设定为0或者为null
    private Integer replyToUid;

    //评论的主体内容
    private String content;

    //评论数
    //TODO 需要做严格的并发控制
    private Integer likes;

    //发布日期
    private Date createTime;

    //更新日期
    private Date updateTime;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getVideoId() {
        return videoId;
    }

    public void setVideoId(Integer videoId) {
        this.videoId = videoId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Long getRootId() {
        return rootId;
    }

    public void setRootId(Long rootId) {
        this.rootId = rootId;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Integer getReplyToUid() {
        return replyToUid;
    }

    public void setReplyToUid(Integer replyToUid) {
        this.replyToUid = replyToUid;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getLikes() {
        return likes;
    }

    public void setLikes(Integer likes) {
        this.likes = likes;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
