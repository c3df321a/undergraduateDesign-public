package qut.behindend.serve.controller;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import qut.behindend.common.Result.Result;
import qut.behindend.pojo.VO.StatisticsVO;
import qut.behindend.pojo.entity.Statistics;
import qut.behindend.serve.service.StatisticsService;

import java.util.List;

@RestController
@Slf4j
public class StatisticsController {

    @Autowired
    StatisticsService statisticsService;

    @GetMapping("/Statistics/id/{id}")
    public Result<List<StatisticsVO>> getStatistics(@PathVariable Long id) {

        log.info("查询统计数据" + id);

        List<StatisticsVO> statisticsListVO = statisticsService.get7Days(id);

        log.info("统计查询结果"+statisticsListVO);

        return Result.success(statisticsListVO);

    }
}
