package qut.behindend.pojo.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {
    private Long id;


    private Long userId;


    private Long detectRecordId;


    private String userQuestion;


    private String llmAnswer;


    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")


    private LocalDateTime updateTime;
}
