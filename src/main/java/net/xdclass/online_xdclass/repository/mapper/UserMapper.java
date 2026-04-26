package net.xdclass.online_xdclass.repository.mapper;

import net.xdclass.online_xdclass.model.entity.User;
import net.xdclass.online_xdclass.vo.UserVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Repository
public interface UserMapper {

    int save(User user);

    User findUserByPhone(@Param("phone") String phone);

    User findUserByPhoneAndPwd(@Param("phone") String phone,@Param("pwd") String Pwd);

    User findUserById(@Param("id") Integer id);

    UserVO findUserVOById(@Param("id") Integer id);

    List<UserVO> getUserInfoByIds(@Param("ids") Set<Integer> ids);

}
