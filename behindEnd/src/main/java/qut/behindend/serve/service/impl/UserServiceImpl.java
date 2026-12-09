package qut.behindend.serve.service.impl;


import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import qut.behindend.common.Exception.AccountLockedException;
import qut.behindend.common.Exception.AccountNotFoundException;
import qut.behindend.common.Exception.PasswordErrorException;
import qut.behindend.common.Result.PageResult;
import qut.behindend.common.constant.MessageConstant;
import qut.behindend.common.constant.StatusConstant;
import qut.behindend.common.context.BaseContext;
import qut.behindend.pojo.DTO.UserDTO;
import qut.behindend.pojo.DTO.UserLoginDTO;
import qut.behindend.pojo.DTO.UserPageQueryDTO;
import qut.behindend.pojo.entity.User;
import qut.behindend.serve.mapper.UserMapper;
import qut.behindend.serve.service.UserService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;


@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);
    @Autowired
    UserMapper userMapper;

    @Override
    public User Login(UserLoginDTO userLoginDTO) {
        String username = userLoginDTO.getUsername();
        String password = userLoginDTO.getPassword();

        User user = userMapper.getByUserName(username);
        if (user == null) {
            //账号不存在
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }

        password = DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8));

        if (!password.equals(user.getPassword())) {
            //密码错误
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }

        if (user.getStatus() == StatusConstant.DISABLE) {
            //账号被锁定
            throw new AccountLockedException(MessageConstant.ACCOUNT_LOCKED);
        }

        BaseContext.setCurrentId(user.getId());

        log.info("BaseContext.currentId:{}",BaseContext.getCurrentId());

        //3、返回实体对象
        return user;
    }

    @Override
    public void InsertUser(UserDTO userDTO) {
        String password = userDTO.getPassword();
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }

        User user = new User();

        BeanUtils.copyProperties(userDTO, user);

        user.setPassword(DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8)));

        user.setStatus(StatusConstant.ENABLE);

        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());

        userMapper.InsertUser(user);

    }

    @Override
    public PageResult selectByPage(UserPageQueryDTO userPageQueryDTO) {
        PageHelper.startPage(userPageQueryDTO.getPage(), userPageQueryDTO.getPageSize());
        Page<User> page = userMapper.pageQuery(userPageQueryDTO);


        long total = page.getTotal();
        List<User> records = page.getResult();



        return new PageResult(total, records);
    }

    @Override
    public User selectById(Long id) {
        User user = userMapper.selectById(id);
        user.setPassword("");

        return user;
    }

    @Override
    public void updateUserStatus(Integer status, Long id) {
        User user = User.builder()
                .id(id)
                .status(status)
                .build();
        userMapper.update(user);
    }

    @Override
    public void updateUser(UserDTO userDTO) {
        User user = new User();
        BeanUtils.copyProperties(userDTO, user);

        String password = userDTO.getPassword();
        if (StringUtils.hasText(password)) {
            user.setPassword(DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8)));
        } else {
            user.setPassword(null);
        }
        user.setUpdateTime(LocalDateTime.now());

        userMapper.update(user);

    }
}
