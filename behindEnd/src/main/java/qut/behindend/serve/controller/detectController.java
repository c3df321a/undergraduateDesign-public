package qut.behindend.serve.controller;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import qut.behindend.common.Result.PageResult;
import qut.behindend.common.Result.Result;
import qut.behindend.pojo.DTO.DetectDTO;
import qut.behindend.pojo.DTO.DetectPageDTO;
import qut.behindend.pojo.VO.DetectVO;
import qut.behindend.serve.service.DetectService;

@RestController
@Slf4j
public class detectController {


    @Autowired
    DetectService detectService;


    @PostMapping("detect/insert")
    public Result<String> insert(@RequestBody DetectDTO detectDTO) {

        log.info("insert detect " + detectDTO);

        detectService.Insert(detectDTO);

        return Result.success();
    }

    @GetMapping("/detect/page")
    public Result<PageResult> page(DetectPageDTO detectPageDTO) {

        log.info("detectPageDTO: {}", detectPageDTO);

        PageResult result = detectService.getByPage(detectPageDTO);

        log.info("result: {}", result);

        return Result.success(result);

    }



}
