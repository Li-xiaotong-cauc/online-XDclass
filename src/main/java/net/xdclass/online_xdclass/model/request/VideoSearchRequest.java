package net.xdclass.online_xdclass.model.request;

/**
 * 用于查找视频的DTO，由ElasticSearch作为搜索引擎
 */
public class VideoSearchRequest {

    private String keyword;

    //排序规则，ASC升序，DESC降序，接收这两种情况
    private String sortOrder;

    //按照评分、或者价格排序
    private String sortBy;

    //页码默认为第一页
    private Integer page = 1;

    //页面长度默认10条
    private final Integer pageSize = 10;

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }
}
