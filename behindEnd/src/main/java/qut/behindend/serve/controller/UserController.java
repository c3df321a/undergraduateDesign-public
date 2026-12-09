package qut.behindend.serve.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import qut.behindend.common.Result.PageResult;
import qut.behindend.common.Result.Result;
import qut.behindend.common.context.BaseContext;
import qut.behindend.common.utils.JwtUtil;
import qut.behindend.pojo.DTO.UserDTO;
import qut.behindend.pojo.DTO.UserLoginDTO;
import qut.behindend.pojo.DTO.UserPageQueryDTO;
import qut.behindend.pojo.VO.UserLoginVO;
import qut.behindend.pojo.entity.User;
import qut.behindend.serve.service.UserService;

@RestController
@Slf4j
public class UserController {


    @Autowired
    UserService userService;

    @Autowired
    JwtUtil jwtUtil;

    @PostMapping("/user/login")
    public Result<UserLoginVO> login(@RequestBody UserLoginDTO userLoginDTO){

        User user = userService.Login(userLoginDTO);

        String token = jwtUtil.createToken(user.getId(), user.getUsername());

        UserLoginVO userLoginVO = UserLoginVO.builder()
                .id(user.getId())
                .userName(user.getUsername())
                .status(user.getStatus())
                .token(token)
                .build();
        return Result.success(userLoginVO);
    }

    /**
     * 退出
     *
     * @return
     */
    @PostMapping("/user/logout")
    public Result<String> logout() {
        log.info("用户退出登录");
        BaseContext.removeCurrentId();
        return Result.success();
    }

    /**
     *
     * @param userDTO
     * @return
     */
    @PostMapping("/user/insert")
    public Result<String> insertUser(@RequestBody UserDTO userDTO) {


        log.info("userInsert");

        userService.InsertUser(userDTO);

        return Result.success();
    }


    /**
     * 分页查询
     * @param userPageQueryDTO
     * @return
     */
    @GetMapping("/user/page")
    public Result<PageResult> userPage(UserPageQueryDTO userPageQueryDTO) {

        PageResult Data = userService.selectByPage(userPageQueryDTO);

        log.info("userPageQueryDTO:{}", userPageQueryDTO);

        return Result.success(Data);
    }




    /**
     * 获取员工id
     * @param id
     * @return id
     */
    @GetMapping("/user/{id}")
    public User GetEmployee(@PathVariable Long id) {

        return userService.selectById(id);
    }


    @PostMapping("/user/status/{status}")
    public Result<String> EmployeeStatus(@PathVariable Integer status,Long id) {


        log.info("启用禁用 {}，{}", status, id);
        userService.updateUserStatus(status,id);

        return Result.success();
    }


    @PutMapping("/user/update")
    public Result<String> UpdateUser(@RequestBody UserDTO userDTO) {



        //employeeDTO.setId();

        userService.updateUser(userDTO);

        return Result.success();
    }
}
