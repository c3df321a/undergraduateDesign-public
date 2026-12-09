package qut.behindend.pojo.VO;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StatisticsVO {

    private Long lineId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime statDate;

    private Long totalDetect;

    private Long totalGood;

    private Long totalContamination;

    private Long totalCrack;

    private Long totalBulge;

    private Long totalDeficiency;

    private Long totalStab;
}
