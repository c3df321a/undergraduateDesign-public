package qut.behindend.pojo.DTO;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;


@Data
public class MessageDTO {


    private Long detectRecordId;


    private String userQuestion;



}
