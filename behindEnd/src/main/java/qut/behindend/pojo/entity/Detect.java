package qut.behindend.pojo.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Detect {

    private Long id;


    private Long lineId;


    private Long userId;


    private Integer detectType;


    private String fileUrl;


    private String bbox;


    private Double qualifiedRate;


    private Integer detectResult;


    //数据格式化
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
