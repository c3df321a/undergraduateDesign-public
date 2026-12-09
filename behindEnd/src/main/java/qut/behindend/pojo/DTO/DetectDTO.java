package qut.behindend.pojo.DTO;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DetectDTO {
    private Long id;


    private Long lineId;


    private Integer detectType;


    private String fileUrl;


    private String bbox;


    private Double qualifiedRate;


    private Integer detectResult;



}
