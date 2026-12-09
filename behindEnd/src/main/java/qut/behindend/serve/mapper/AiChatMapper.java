package qut.behindend.serve.mapper;


import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Service;
import qut.behindend.pojo.VO.MessageVO;
import qut.behindend.pojo.entity.Message;

import java.util.List;

@Mapper
public interface AiChatMapper {


    @Insert("INSERT INTO pill_detection_db.llm_chat_record" +
            "(pill_detection_db.llm_chat_record.user_id, " +
            "pill_detection_db.llm_chat_record.detect_record_id, " +
            "pill_detection_db.llm_chat_record.user_question, " +
            "pill_detection_db.llm_chat_record.llm_answer) " +
            "values (#{userId},#{detectRecordId},#{userQuestion},#{llmAnswer})")
    void insert(Message message);

    @Select("select * from pill_detection_db.llm_chat_record where detect_record_id = #{detectRecordId}")
    List<MessageVO> getByDetectRecordId(Long detectRecordId);
}
