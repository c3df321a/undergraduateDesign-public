package qut.behindend.pojo.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import qut.behindend.common.Result.PageResult;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Statistics {

    private Long id;

    private Long lineId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate statDate;

    private Long totalDetect;

    private Long totalGood;

    private Long totalContamination;

    private Long totalCrack;

    private Long totalBulge;

    private Long totalDeficiency;

    private Long totalStab;


    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

}
