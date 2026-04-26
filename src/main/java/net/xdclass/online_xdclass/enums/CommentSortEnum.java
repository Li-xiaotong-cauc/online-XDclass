package net.xdclass.online_xdclass.enums;

/**
 * 评论区排序策略枚举
 */
public enum CommentSortEnum {

    HOT(1, "按热度排序（点赞最多）"),
    NEW(2, "按时间排序（最新发布）");

    private final int code;
    private final String desc;

    CommentSortEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
