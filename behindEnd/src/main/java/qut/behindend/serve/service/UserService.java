package qut.behindend.serve.service;


import qut.behindend.common.Result.PageResult;
import qut.behindend.pojo.DTO.UserDTO;
import qut.behindend.pojo.DTO.UserLoginDTO;
import qut.behindend.pojo.DTO.UserPageQueryDTO;
import qut.behindend.pojo.entity.User;

public interface UserService {

    User Login(UserLoginDTO userLoginDTO);

    void InsertUser(UserDTO userDTO);

    PageResult selectByPage(UserPageQueryDTO userPageQueryDTO);

    User selectById(Long id);

    void updateUser(UserDTO userDTO);

    void updateUserStatus(Integer status, Long id);
}
