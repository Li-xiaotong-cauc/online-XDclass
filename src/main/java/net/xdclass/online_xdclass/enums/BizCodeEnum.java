package net.xdclass.online_xdclass.enums;

public enum BizCodeEnum {
    SUCCESS(0, "操作成功"),
    SERVICE_BUSY(1,"服务繁忙，请稍后再试"),
    ILLEGAL_AFFECTED_ROWS(2,"传入了非法的数据库修改值，只能为0、1或2"),
    NULL_REQUEST_ERROR(3,"请求体为空！"),
    CAPTCHA_ERROR(10001, "图形验证码错误或已过期"),
    SMS_SEND_FREQUENT(10002, "短信发送过于频繁，请稍后再试"),
    SMS_CAPTCHA_ERROR(10003,"短信验证码错误或已过期"),
    OP_FREQUENT(10004,"操作过于频繁，请稍后再试"),
    USER_NOT_EXIST(20001, "用户不存在"),
    ACCOUNT_ALREADY_EXIST(20002,"该手机号已被注册"),
    VIDEO_NOT_EXIST(30001,"该视频不存在或已下架"),
    COMMENT_NOT_EXIST(30002,"该评论已被删除或屏蔽"),
    ILLEGAL_SORT_TYPE(30003,"传入了非法的排序规则"),
    ILLEGAL_CURSOR_FORMAT(30004,"非法的游标格式"),
    ILLEGAL_TOGGLE_LIKE_ACTION(30005,"非法的action请求格式，只能为0或1"),
    ILLEGAL_VIDEO_SEARCH_REQ(30006,"非法的视频搜索请求");

    private int code;
    private String msg;

    BizCodeEnum(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
}
