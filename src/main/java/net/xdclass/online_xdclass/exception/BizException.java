package net.xdclass.online_xdclass.exception;

import net.xdclass.online_xdclass.enums.BizCodeEnum;

public class BizException extends RuntimeException{

    private Integer code;

    private String msg;

    public BizException(BizCodeEnum bizCodeEnum){
        this.code = bizCodeEnum.getCode();
        this.msg = bizCodeEnum.getMsg();
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
}
