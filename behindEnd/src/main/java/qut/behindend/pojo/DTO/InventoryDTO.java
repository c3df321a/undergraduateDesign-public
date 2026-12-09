package qut.behindend.pojo.DTO;

import lombok.Data;

@Data
public class InventoryDTO {

    private long id;


    private String pillName;


    private String remark;

    private int status;

    private Integer detectResult;

}
