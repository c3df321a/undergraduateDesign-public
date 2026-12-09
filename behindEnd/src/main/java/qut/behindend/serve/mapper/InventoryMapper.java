package qut.behindend.serve.mapper;


import com.github.pagehelper.Page;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import qut.behindend.pojo.DTO.InventoryPageDTO;
import qut.behindend.pojo.VO.InventoryVO;
import qut.behindend.pojo.entity.Inventory;

import java.util.List;

@Mapper
public interface InventoryMapper {

    @Insert("INSERT INTO pill_detection_db.pill_inventory"+
            "(pill_name, stock_num, status, remark, create_time, update_time)" +
            "values " +
            "(#{pillName},#{stock_num},#{status},#{remark},#{createTime},#{updateTime})")
    void Insert(Inventory inventory);


    @Delete("delete from " +
            "pill_detection_db.pill_inventory " +
            "where id = #{id}")
    void Delete(long id);


    void Update(Inventory inventory);


    Page<InventoryVO> selectByPage(InventoryPageDTO inventoryService);


    @Select("select * from pill_detection_db.pill_inventory where id = #{id}")
    InventoryVO getById(long id);

    @Select("select pill_detection_db.pill_inventory.id, " +
            "pill_detection_db.pill_inventory.pill_name ," +
            "pill_detection_db.pill_inventory.status" +
            " from pill_detection_db.pill_inventory")
    List<InventoryVO> getAll();
}
