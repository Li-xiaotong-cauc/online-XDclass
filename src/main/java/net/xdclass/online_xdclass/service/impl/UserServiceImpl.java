package net.xdclass.online_xdclass.service.impl;

import net.xdclass.online_xdclass.enums.BizCodeEnum;
import net.xdclass.online_xdclass.exception.CaptchaException;
import net.xdclass.online_xdclass.model.entity.User;
import net.xdclass.online_xdclass.exception.XDException;
import net.xdclass.online_xdclass.repository.mapper.UserMapper;
import net.xdclass.online_xdclass.model.request.SendSmsRequest;
import net.xdclass.online_xdclass.service.UserService;
import net.xdclass.online_xdclass.util.CommonUtils;
import net.xdclass.online_xdclass.util.EmailUtil;
import net.xdclass.online_xdclass.util.JWTUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private EmailUtil emailUtil;

    /**
     * 该方法用于发送短信验证码 发送和返回值应异步进行 以保证不阻塞主线程
     * @param req 此为包装好的请求体DTO
     * @return 1 表示发送成功 如果遇到问题将会直接抛出异常 交由前端处理
     */
    @Override
    public int sendSms(SendSmsRequest req) {

        //首先对请求解包 先检查图形验证码是否正确
        String captchaKey = "captcha:"+req.getCaptchaKey();
        String picCode = req.getPicCode();

        String cacheCode = redisTemplate.opsForValue().get(captchaKey);
        if(cacheCode == null || !cacheCode.equalsIgnoreCase(picCode)){
            //抛出异常，将由全局异常处理器捕获并发送至前端 由前端处理异常
            throw new CaptchaException(BizCodeEnum.CAPTCHA_ERROR);
        }
        //通过图形验证码校验，允许发送短信验证码，首先销毁缓存中的图形验证码 防止多次请求
        redisTemplate.delete(captchaKey);

        String coolDownKey = "sms:cooldown:"+req.getPhone();
        if(redisTemplate.hasKey(coolDownKey)){
            //防止频繁发送短信 若冷却期未结束则直接抛出异常
            throw new CaptchaException(BizCodeEnum.SMS_SEND_FREQUENT);
        }

        //生成六位数随机验证码
        String smsCode = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));

        //使用Lua脚本，保证写入验证码和重置冷却锁的操作为原子性操作 避免并发情况下的问题
        //设定脚本模板
        String script =
                "redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[2]) \n" +
                "redis.call('SET', KEYS[2], ARGV[3], 'EX', ARGV[4]) \n" +
                "return 1";

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);


        String smsCodeKey = "sms:code:"+req.getPhone();
        //准备填充脚本的keys数据
        List<String> keys = Arrays.asList(smsCodeKey,coolDownKey);

        Object[] args = new Object[]{
                smsCode,  //验证码本体
                "300",    //验证码的过期时间 单位：秒
                "Locked", //冷却锁的value
                "60"      //冷却锁的过期时间，单位：秒
        };

        //执行脚本
        Long result = redisTemplate.execute(redisScript, keys, args);

        //用工具类 异步发送邮件 网络I/O不能阻塞主线程
        emailUtil.sendHtmlVerificationCode(req.getPhone(),smsCode);

        return 1; //成功
    }

    @Override
    public void verifyPhoneCode(String phone,String phoneCode) {

        String smsCodeKey = "sms:code:" + phone;

        //TODO 使用Lua脚本 保证Redis检验验证码的查删操作的原子性
        String script =
                "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                        "   return redis.call('del', KEYS[1]) " +
                        "else " +
                        "   return 0 " +
                        "end";

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);
        //得到查询结果
        Long result = redisTemplate.execute(redisScript, Collections.singletonList(smsCodeKey), phoneCode);
        if(result == 0L){
            throw new CaptchaException(BizCodeEnum.SMS_CAPTCHA_ERROR);
        }
        //若没有抛出异常则说明验证通过
    }

    @Override
    public int save(Map<String,String> userInfo) {

        //向Redis中申请一把注册锁 同一时间只能有一个人持有同一个号码进行注册
        String registerLockKey = "register:lock:"+userInfo.get("phone");
        //如果成功 应该返回True
        Boolean isLocked = redisTemplate.opsForValue().setIfAbsent(registerLockKey, "Locked");

        if(Boolean.FALSE.equals(isLocked)){
            //未持有锁，直接抛出异常
            throw new CaptchaException(BizCodeEnum.OP_FREQUENT);
        }

        //没有抛出异常，可以正常开始注册 这里将为用户自动填充完整信息 如果userInfo中缺少了必要信息 将会返回null
        User user = parseToUser(userInfo);

        //缺少完整信息 注册失败 返回-1
        if(user == null) return -1;
        redisTemplate.delete(registerLockKey);
        //phone字段是一个唯一索引 如果使重复使用号码注册 MySQL会自动抛出一个异常
        //只需要在异常处理器里拦截DuplicateKeyException，即可规范化输出
        return userMapper.save(user);
    }

    private User parseToUser(Map<String, String> userInfo) {
        if(userInfo.containsKey("name") && userInfo.containsKey("phone") && userInfo.containsKey("pwd")){
            User user = new User();
            user.setName(userInfo.get("name"));
            user.setPhone(userInfo.get("phone"));
            String MD5Pwd = CommonUtils.calculateMD5(userInfo.get("pwd"));
            user.setPwd(MD5Pwd);
            user.setHeadImg(getRandomImg());
            user.setCreateTime(new Date());

            return user;
        }
        return null;
    }

    private static final String [] headImg = {
            "https://xd-video-pc-img.oss-cn-beijing.aliyuncs.com/xdclass_pro/default/head_img/12.jpeg",
            "https://xd-video-pc-img.oss-cn-beijing.aliyuncs.com/xdclass_pro/default/head_img/11.jpeg",
            "https://xd-video-pc-img.oss-cn-beijing.aliyuncs.com/xdclass_pro/default/head_img/13.jpeg",
            "https://xd-video-pc-img.oss-cn-beijing.aliyuncs.com/xdclass_pro/default/head_img/14.jpeg",
            "https://xd-video-pc-img.oss-cn-beijing.aliyuncs.com/xdclass_pro/default/head_img/15.jpeg"
    };

    public String getRandomImg(){

        Random random = new Random();

        int size = headImg.length;


        return headImg[random.nextInt(size)];
    }

    @Override
    public User findUserByPhone(String phone) {
        User user = userMapper.findUserByPhone(phone);

        if(user == null) throw new XDException(500,"手机号错误或该手机号未注册！");

        //System.out.println("根据用户信息生成的token：" + JWTUtils.generateJsonWebToken(user));

        return user;
    }

    @Override
    public String findByPhoneAndPwd(String phone, String pwd) {

        User user = userMapper.findUserByPhoneAndPwd(phone,CommonUtils.calculateMD5(pwd));

        if(user == null) throw new XDException(500,"通过号码和密码查照片返回了空对象！");

        String token = JWTUtils.generateJsonWebToken(user);

        return token;
    }

    @Override
    public User findUserById(Integer id) {

        User user = userMapper.findUserById(id);

        return user;
    }
}
