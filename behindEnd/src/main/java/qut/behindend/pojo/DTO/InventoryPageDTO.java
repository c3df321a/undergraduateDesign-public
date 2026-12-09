package qut.behindend.pojo.DTO;


import lombok.Data;

@Data
public class InventoryPageDTO {

    //药丸名
    private String pillName;

    //页码
    private int page;

    //每页显示记录数
    private int pageSize;


}
