package net.xdclass.online_xdclass.model.request;

import net.xdclass.online_xdclass.enums.CommentSortEnum;

public class CommentQueryRequest {

    private Integer videoId;

    /**
     * 根节点的id，可以由此判断用户请求展开的是视频的评论列表还是某个评论的回复列表
     */
    private Long rootId;

    /**
     * 枚举类型的排序类型：
     * 按热度/按日期
     * 回复列表的排序规则直接设定为 按日期排序
     */
    private CommentSortEnum sortType;

    private String cursor;     //只传入上一页最后一条评论的ID，避免前端传来有风险的页数

    private Integer pageSize = 20;     //默认20 取值范围在1到50之间

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getVideoId() {
        return videoId;
    }

    public void setVideoId(Integer videoId) {
        this.videoId = videoId;
    }

    public Long getRootId() {
        return rootId;
    }

    public void setRootId(Long rootId) {
        this.rootId = rootId;
    }

    public CommentSortEnum getSortType() {
        return sortType;
    }

    public void setSortType(CommentSortEnum sortType) {
        this.sortType = sortType;
    }

    public String getCursor() {
        return cursor;
    }

    public void setCursor(String cursor) {
        this.cursor = cursor;
    }
}
