package net.xdclass.online_xdclass.service;

import net.xdclass.online_xdclass.model.entity.User;
import net.xdclass.online_xdclass.model.request.SendSmsRequest;

import java.util.Map;

public interface UserService {

    int save(Map<String,String> userInfo);

    User findUserByPhone(String phone);

    String findByPhoneAndPwd(String phone, String pwd);

    User findUserById(Integer id);

    int sendSms(SendSmsRequest req);

    void verifyPhoneCode(String phone,String phoneCode);

}
