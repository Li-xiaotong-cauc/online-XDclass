package net.xdclass.online_xdclass.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.io.Serializable;

public class UserVO implements Serializable {

    @JsonIgnore
    private Integer id;

    private String userName;

    private String avatarUrl;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
