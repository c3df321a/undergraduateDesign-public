package qut.behindend.serve.service;

import qut.behindend.pojo.VO.StatisticsVO;

import java.util.List;

public interface StatisticsService {
    List<StatisticsVO> get7Days(Long id);
}
