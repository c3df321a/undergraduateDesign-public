package qut.behindend.pojo.VO;


import lombok.Data;

@Data
public class InventoryVO {
    private long id;

    private String pillName;

    private long stockNum;

    private int status;

    private String remark;
}
