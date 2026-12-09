package qut.behindend.serve.mapper;


import com.github.pagehelper.Page;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import qut.behindend.pojo.DTO.UserPageQueryDTO;
import qut.behindend.pojo.entity.User;


@Mapper
public interface UserMapper {
    @Select("select * from sys_user where username = #{username}")
    User getByUserName(String username);



    //TODO 这里应该有一个autofill
    @Insert("insert into sys_user " +
            "(username, password, status, create_time, update_time)" +
            " values" +
            "( #{username},#{password},#{status},#{createTime},#{updateTime})")

    void InsertUser(User user);

    Page<User> pageQuery(UserPageQueryDTO userPageQueryDTO);


    @Select("select * from sys_user where id = #{id}")
    User selectById(Long id);

    void update(User user);
}
