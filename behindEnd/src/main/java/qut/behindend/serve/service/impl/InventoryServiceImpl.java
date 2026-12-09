package qut.behindend.serve.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import qut.behindend.common.Result.PageResult;
import qut.behindend.common.constant.StatusConstant;
import qut.behindend.pojo.DTO.InventoryDTO;
import qut.behindend.pojo.DTO.InventoryPageDTO;
import qut.behindend.pojo.VO.InventoryVO;
import qut.behindend.pojo.entity.Inventory;
import qut.behindend.serve.mapper.InventoryMapper;
import qut.behindend.serve.service.InventoryService;

import java.time.LocalDateTime;
import java.util.List;


@Service
@Slf4j
public class InventoryServiceImpl implements InventoryService {

    @Autowired
    InventoryMapper inventoryMapper;

    @Override
    public void Insert(InventoryDTO inventoryDTO) {

        Inventory inventory = new Inventory();
        BeanUtils.copyProperties(inventoryDTO, inventory);

        inventory.setStockNum(0);

        inventory.setStatus(StatusConstant.DISABLE);

        inventory.setCreateTime(LocalDateTime.now());
        inventory.setUpdateTime(LocalDateTime.now());

        log.info("insert inventory : {}", inventory);

        inventoryMapper.Insert(inventory);

    }


    @Override
    public void Delete(long id) {

        inventoryMapper.Delete(id);

    }

    @Override
    public void Update(InventoryDTO inventoryDTO) {
        Inventory inventory = new Inventory();

        log.info("inventoryDTO:{}", inventoryDTO);

        BeanUtils.copyProperties(inventoryDTO, inventory);
        log.info("inventory:{}", inventory);
        inventory.setUpdateTime(LocalDateTime.now());


        inventoryMapper.Update(inventory);
    }

    @Override
    public PageResult getByPage(InventoryPageDTO inventoryPageDTO) {
        PageHelper.startPage(inventoryPageDTO.getPage(),inventoryPageDTO.getPageSize());
        Page<InventoryVO> page =  inventoryMapper.selectByPage(inventoryPageDTO);

        return new PageResult(page.getTotal(),page.getResult());
    }

    @Override
    public InventoryVO getByid(long id) {


        return inventoryMapper.getById(id);
    }

    @Override
    public List<InventoryVO> getAll() {
        return inventoryMapper.getAll();
    }

    @Override
    public void Inc(InventoryDTO inventoryDTO) {

        InventoryVO inventoryVO = this.getByid(inventoryDTO.getId());

        Inventory inventory = new Inventory();

        BeanUtils.copyProperties(inventoryVO, inventory);

        log.info("inventory:{}", inventory);

        inventory.setStockNum(inventory.getStockNum() + 1);
        log.info("inventory:{}", inventory);

        inventoryMapper.Update(inventory);


    }


}
