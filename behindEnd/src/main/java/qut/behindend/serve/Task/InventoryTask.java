package qut.behindend.serve.Task;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import qut.behindend.common.constant.DetectResultConstant;
import qut.behindend.pojo.VO.DetectVO;
import qut.behindend.pojo.VO.InventoryVO;
import qut.behindend.pojo.entity.Statistics;
import qut.behindend.serve.mapper.StatisticsMapper;
import qut.behindend.serve.service.DetectService;
import qut.behindend.serve.service.InventoryService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class InventoryTask {

    @Autowired
    DetectService detectService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    StatisticsMapper statisticsMapper;

    @Scheduled(cron = "0 0 0 * * ?")
    public void task() {

        List<InventoryVO> inventoryVOList = inventoryService.getAll();
        for (InventoryVO inventoryVO : inventoryVOList) {
            List<DetectVO> detectVOList = detectService.getByLineId(inventoryVO.getId());

            Long Total = (long) detectVOList.size();
            Long detectGoodCount = 0L;
            Long detectContaminationCount = 0L;
            Long detectCrackCount = 0L;
            Long detectBulgeCount = 0L;
            Long detectDeficiencyCount = 0L;
            Long detectStabCount = 0L;


            for (DetectVO detectVO : detectVOList) {
                if (detectVO.getDetectResult().equals(DetectResultConstant.good)) {
                    detectGoodCount++;
                } else if (detectVO.getDetectResult().equals(DetectResultConstant.contamination)) {
                    detectContaminationCount++;
                } else if (detectVO.getDetectResult().equals(DetectResultConstant.crack)) {
                    detectCrackCount++;
                }else if (detectVO.getDetectResult().equals(DetectResultConstant.stab)) {
                    detectStabCount++;
                }else if (detectVO.getDetectResult().equals(DetectResultConstant.bulge)) {
                    detectBulgeCount++;
                }
                else if (detectVO.getDetectResult().equals(DetectResultConstant.deficiency)) {
                    detectDeficiencyCount++;
                }
            }

            Statistics statistics =new Statistics();

            statistics.setLineId(inventoryVO.getId());

            statistics.setStatDate(LocalDate.now());

            statistics.setTotalDetect(Total);

            statistics.setTotalGood(detectGoodCount);

            statistics.setTotalContamination(detectContaminationCount);

            statistics.setTotalCrack(detectCrackCount);

            statistics.setTotalBulge(detectBulgeCount);

            statistics.setTotalDeficiency(detectDeficiencyCount);

            statistics.setTotalStab(detectStabCount);

            statistics.setCreateTime(LocalDateTime.now());

            log.info("statistic:" + statistics);

            statisticsMapper.Insert(statistics);
        }


    }
}
