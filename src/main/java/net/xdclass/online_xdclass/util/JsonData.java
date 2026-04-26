package net.xdclass.online_xdclass.util;



public class JsonData {

    private int code;

    private Object data;

    private String message;

    public JsonData() {

    }

    public JsonData(String message) {
        this.message = message;
    }

    public JsonData(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public JsonData(int code, Object data, String message) {
        this.code = code;
        this.data = data;
        this.message = message;
    }

    public static JsonData buildError(String msg){

        return new JsonData(-1,msg);

    }

    public static JsonData buildError(int status, String msg){

        return new JsonData(status,msg);

    }

    public static JsonData buildSuccess(String customMessage){

        return new JsonData(0,customMessage);

    }

    public static JsonData buildSuccess(Object obj,String customMessage){

        return new JsonData(0,obj,customMessage);

    }

    public static JsonData transferDTO(Object obj,String message){

        return new JsonData(0,obj,message);

    }



    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }
}
