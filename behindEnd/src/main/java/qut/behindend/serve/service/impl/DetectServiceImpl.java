package qut.behindend.serve.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.InjectionMetadata;
import org.springframework.stereotype.Service;
import qut.behindend.common.Result.PageResult;
import qut.behindend.common.constant.DetectResultConstant;
import qut.behindend.common.context.BaseContext;
import qut.behindend.pojo.DTO.DetectDTO;
import qut.behindend.pojo.DTO.DetectPageDTO;
import qut.behindend.pojo.DTO.InventoryDTO;
import qut.behindend.pojo.VO.DetectVO;
import qut.behindend.pojo.entity.Detect;
import qut.behindend.pojo.entity.Inventory;
import qut.behindend.serve.mapper.DetectMapper;
import qut.behindend.serve.mapper.InventoryMapper;
import qut.behindend.serve.service.DetectService;
import qut.behindend.serve.service.InventoryService;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;


@Service
public class DetectServiceImpl implements DetectService {

    private static final Logger log = LoggerFactory.getLogger(DetectServiceImpl.class);
    @Autowired DetectMapper detectMapper;
    @Autowired InventoryService inventoryService;


    @Override
    public void Insert(DetectDTO detectDTO) {

        Detect detect = new Detect();
        BeanUtils.copyProperties(detectDTO, detect);

        log.info("BaseContext{}",BaseContext.getCurrentId());

        detect.setUserId(BaseContext.getCurrentId());




        detect.setCreateTime(LocalDateTime.now());

        log.info("detect  :{}",detect);

        detectMapper.Insert(detect);

        if(detect.getDetectResult()== DetectResultConstant.good){

            InventoryDTO inventoryDTO = new InventoryDTO();
            inventoryDTO.setId(detect.getLineId());
            log.info(inventoryDTO.toString());
            inventoryService.Inc(inventoryDTO);
        }


    }

    @Override
    public PageResult getByPage(DetectPageDTO detectPageDTO) {
        PageHelper.startPage(detectPageDTO.getPage(),detectPageDTO.getPageSize());
        Page<DetectVO> page =  detectMapper.selectByPage(detectPageDTO);

        return new PageResult(page.getTotal(),page.getResult());
    }


    @Override
    public List<DetectVO> getByLineId(Long lineId) {

        // 1. 在Java中计算当天的开始时间（00:00:00）
        LocalDateTime todayStart = LocalDateTime.now().with(LocalTime.MIN);
        // 2. 计算当天的结束时间（第二天00:00:00，用 < 避免包含第二天）
        LocalDateTime todayEnd = LocalDateTime.now().plusDays(1).with(LocalTime.MIN);

        return detectMapper.selectByLineId(lineId,todayStart,todayEnd);
    }
}
