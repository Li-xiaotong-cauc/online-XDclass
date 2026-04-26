package net.xdclass.online_xdclass.model.request;

import java.util.HashMap;
import java.util.Map;

public class RegisterRequest {

    private Map<String,String> userInfo = new HashMap<>();

    private String phoneCode;

    public Map<String, String> getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(Map<String, String> userInfo) {
        this.userInfo = userInfo;
    }

    public String getPhoneCode() {
        return phoneCode;
    }

    public void setPhoneCode(String phoneCode) {
        this.phoneCode = phoneCode;
    }
}
