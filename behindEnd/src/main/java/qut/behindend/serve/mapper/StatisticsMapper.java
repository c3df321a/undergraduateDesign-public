package qut.behindend.serve.mapper;


import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import qut.behindend.pojo.VO.StatisticsVO;
import qut.behindend.pojo.entity.Statistics;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface StatisticsMapper {

    @Insert("INSERT INTO pill_detection_db.pill_daily_stat" +
            "(stat_date, total_detect, total_good, create_time, line_id, " +
            "total_contamination, total_crack,total_bulge,total_deficiency,total_stab)" +
            "values " +
            "(#{statDate}, #{totalDetect}, #{totalGood}, #{createTime}, " +
            "#{lineId}, #{totalContamination}, #{totalCrack},#{totalBulge},#{totalDeficiency},#{totalStab})")
    void Insert(Statistics statistics);

    @Select("select * from pill_detection_db.pill_daily_stat " +
            "where line_id = #{id} " +
            "AND stat_date >= #{startDate} " +
            "AND stat_date <= #{yesterday}")
    List<StatisticsVO> get7Days(Long id, LocalDate startDate, LocalDate yesterday);
}
