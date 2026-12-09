package qut.behindend.serve.service;


import qut.behindend.common.Result.PageResult;
import qut.behindend.pojo.DTO.DetectDTO;
import qut.behindend.pojo.DTO.DetectPageDTO;
import qut.behindend.pojo.VO.DetectVO;

import java.util.List;


public interface DetectService {
    void Insert(DetectDTO detectDTO);

    PageResult getByPage(DetectPageDTO detectPageDTO);

    List<DetectVO> getByLineId(Long lineId);
}
