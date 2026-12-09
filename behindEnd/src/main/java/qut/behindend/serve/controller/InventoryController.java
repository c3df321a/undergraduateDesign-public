package qut.behindend.serve.controller;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import qut.behindend.common.Result.PageResult;
import qut.behindend.common.Result.Result;
import qut.behindend.pojo.DTO.InventoryDTO;
import qut.behindend.pojo.DTO.InventoryPageDTO;
import qut.behindend.pojo.VO.InventoryVO;
import qut.behindend.serve.service.InventoryService;

import java.util.List;

@RestController
@Slf4j
public class InventoryController {

    @Autowired
    InventoryService inventoryService;

    //增
    @PostMapping("/inv/insert")
    public Result<String> insertInventory(@RequestBody InventoryDTO inventoryDTO) {
        log.info("invInsert{}", inventoryDTO);

        inventoryService.Insert(inventoryDTO);

        return Result.success("success");
    }
    //删
    @PostMapping("/inv/delete")
    public Result<String> deleteInventory(long id) {

        log.info("invDelete");

        inventoryService.Delete(id);

        return Result.success("success");
    }
    //改

    @PostMapping("/inv/update")
    public Result<String> updateInventory(@RequestBody InventoryDTO inventoryDTO) {

        log.info("invUpdate{}",inventoryDTO);

        inventoryService.Update(inventoryDTO);

        return Result.success("success");

    }

    //查
    //分页查
    @GetMapping ("/inv/page")
    public Result<PageResult> pageInventory(InventoryPageDTO inventoryPageDTO) {

        log.info("invPage");

        PageResult result = inventoryService.getByPage(inventoryPageDTO);

        log.info("result{}",result);

        return Result.success(result);

    }


    //id查
    @GetMapping("/inv/id/{id}")
    public Result<InventoryVO> idInventory(@PathVariable long id) {
        log.info("invId");

        InventoryVO inventoryVO = inventoryService.getByid(id);

        return Result.success(inventoryVO);
    }

    @PostMapping("/inv/getAll")
    public Result<List<InventoryVO>> getAllInventory() {


        log.info("invGetAll");
        List<InventoryVO> listInventoryVO = inventoryService.getAll();

        return Result.success(listInventoryVO);
    }

    @PostMapping("/inv/inc")
    public Result<String> incInventory(@RequestBody InventoryDTO inventoryDTO) {

        inventoryService.Inc(inventoryDTO);

        return Result.success("success");
    }
}
