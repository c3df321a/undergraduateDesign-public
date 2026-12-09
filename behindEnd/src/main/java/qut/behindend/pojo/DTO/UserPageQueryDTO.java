package qut.behindend.pojo.DTO;


import lombok.Data;

@Data
public class UserPageQueryDTO {
    //用户名
    private String username;

    //页码
    private int page;

    //每页显示记录数
    private int pageSize;

}
