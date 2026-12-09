package qut.behindend.serve.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import qut.behindend.pojo.VO.StatisticsVO;
import qut.behindend.serve.mapper.StatisticsMapper;
import qut.behindend.serve.service.StatisticsService;

import java.time.LocalDate;
import java.util.List;

@Service
@Slf4j
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    StatisticsMapper statisticsMapper;

    @Override
    public List<StatisticsVO> get7Days(Long id) {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate startDate = yesterday.minusDays(6);

        log.info("startDate:{}", startDate);
        log.info("yesterday:{}", yesterday);

        log.info("service层查询结果：" + statisticsMapper.get7Days(id, startDate, yesterday));
        return statisticsMapper.get7Days(id, startDate, yesterday);
    }
}
