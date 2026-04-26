package net.xdclass.online_xdclass.controller;

import com.wf.captcha.SpecCaptcha;
import net.xdclass.online_xdclass.model.entity.User;
import net.xdclass.online_xdclass.model.request.LoginRequest;
import net.xdclass.online_xdclass.model.request.RegisterRequest;
import net.xdclass.online_xdclass.model.request.SendSmsRequest;
import net.xdclass.online_xdclass.service.UserService;
import net.xdclass.online_xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("api/v1/pri/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @PostMapping("register")
    public JsonData register(@RequestBody RegisterRequest registerRequest){

        Map<String,String> userInfo = registerRequest.getUserInfo();

        //先验证短信验证码是否正确或者是否过期
        userService.verifyPhoneCode(userInfo.get("phone"),registerRequest.getPhoneCode());

        int row = userService.save(registerRequest.getUserInfo());

        return row == 1 ? JsonData.buildSuccess("注册成功") : JsonData.buildError("注册失败，请完善信息");
    }

    /**
     * 此mapping用来向用户发送验证码
     * @param req 此为DTO 主要载荷为用户手机号 图片验证码 手机验证码的Key
     * @return JsonData
     */
    @PostMapping("send_sms")
    public JsonData sendSms(@RequestBody SendSmsRequest req){

        //TODO Service层的验证和发送业务
        int sendSuccess = userService.sendSms(req);

        return sendSuccess == 1?JsonData.buildSuccess("验证码发送成功，有效期5分钟"):JsonData.buildError("发送失败，请重试");
    }

    /**
     * 此 mapping 用来生成图形验证码 并将验证码值存入到Redis（UUID作为Key）
     * @return JsonData 包含 UUID 和 Base64 图片
     */
    @GetMapping("captcha")
    public JsonData getCaptcha() {
        // 1. 配置图形验证码的基本参数 (宽130, 高48, 4位字符)
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);

        // 2. 获取生成的验证码文本 (转小写，方便后续忽略大小写校验)
        String code = specCaptcha.text().toLowerCase();

        // 3. 生成全局唯一的 UUID 作为 Redis 的 Key
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String redisKey = "captcha:" + uuid;

        // 4. 将验证码文本存入 Redis，设置 60 秒过期时间
        redisTemplate.opsForValue().set(redisKey, code, 60, TimeUnit.SECONDS);

        // 5. 将 UUID 和 Base64 图片组装返回给前端
        Map<String, String> resultMap = new HashMap<>();
        resultMap.put("uuid", uuid);
        resultMap.put("imgBase64", specCaptcha.toBase64());

        // 假设 JsonData 是你之前封装好的统一响应类
        return JsonData.buildSuccess(resultMap,"图形验证码信息已发送至前端");
    }


    @RequestMapping("find_user_by_phone")
    public JsonData findUserByPhone(String phone){
        User user = userService.findUserByPhone(phone);

        return JsonData.transferDTO(user,"查找完成");
    }

    @PostMapping("login")
    public JsonData login(@RequestBody LoginRequest loginRequest){

        String token = userService.findByPhoneAndPwd(loginRequest.getPhone(),loginRequest.getPwd());

        return token == null
                ? JsonData.buildError("账号或密码错误，返回了空的token！")
                : JsonData.transferDTO(token,"登录成功");
    }

    @RequestMapping("find_by_token")
    public JsonData findUserByToken(HttpServletRequest request){

        Integer userId = (Integer) request.getAttribute("user_id");

        if(userId == null) return JsonData.buildError("查询失败，请先登录");

        User user = userService.findUserById(userId);

        return JsonData.transferDTO(user,"查询成功");
    }


}
