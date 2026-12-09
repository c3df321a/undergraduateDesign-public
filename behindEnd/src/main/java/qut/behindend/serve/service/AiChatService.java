package qut.behindend.serve.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import qut.behindend.pojo.DTO.MessageDTO;

public interface AiChatService {
    SseEmitter chat(MessageDTO messageDTO);
}
