package qut.behindend.serve.mapper;


import com.github.pagehelper.Page;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import qut.behindend.pojo.DTO.DetectPageDTO;
import qut.behindend.pojo.VO.DetectVO;
import qut.behindend.pojo.entity.Detect;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface DetectMapper {
    @Insert("insert into pill_detection_db.pill_detect_record" +
            "(line_id, user_id, detect_type, file_url, bbox, qualified_rate, detect_result, create_time) " +
            "VALUES " +
            "(#{lineId},#{userId},#{detectType},#{fileUrl},#{bbox},#{qualifiedRate},#{detectResult},#{createTime})")
    void Insert(Detect detect);

    Page<DetectVO> selectByPage(DetectPageDTO detectPageDTO);


    @Select("select * from pill_detection_db.pill_detect_record " +
            "where line_id = #{lineId} " +
            "AND create_time >= #{todayStart} " +  // 末尾加空格
            "AND create_time < #{todayEnd}")
    List<DetectVO> selectByLineId(Long lineId, LocalDateTime todayStart, LocalDateTime todayEnd);


    @Select("select * from pill_detect_record where id = #{detectRecordId}")
    DetectVO selectById(Long detectRecordId);
}
