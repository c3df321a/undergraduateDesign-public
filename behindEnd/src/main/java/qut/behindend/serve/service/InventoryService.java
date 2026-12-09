package qut.behindend.serve.service;

import qut.behindend.common.Result.PageResult;
import qut.behindend.pojo.DTO.InventoryDTO;
import qut.behindend.pojo.DTO.InventoryPageDTO;
import qut.behindend.pojo.VO.InventoryVO;

import java.util.List;

public interface InventoryService {
    void Insert(InventoryDTO inventoryDTO);

    void Delete(long id);

    void Update(InventoryDTO inventoryDTO);

    PageResult getByPage(InventoryPageDTO inventoryService);

    InventoryVO getByid(long id);

    List<InventoryVO> getAll();

    void Inc(InventoryDTO inventoryDTO);

}
