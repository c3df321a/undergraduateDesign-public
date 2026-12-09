package qut.behindend.pojo.DTO;

import lombok.Data;

@Data
public class DetectPageDTO {
    //药丸名
    private Long lineId;

    //页码
    private int page;

    //每页显示记录数
    private int pageSize;

}
