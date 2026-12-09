package qut.behindend.serve.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import qut.behindend.pojo.DTO.MessageDTO;
import qut.behindend.serve.service.AiChatService;

@RestController
@Slf4j
public class AiChatController {

    @Autowired
    AiChatService aiChatService;

    @PostMapping(value = "ai/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody MessageDTO messageDTO) {
        log.info("SSE chat request: detectRecordId={}, question={}",
                messageDTO.getDetectRecordId(), messageDTO.getUserQuestion());
        return aiChatService.chat(messageDTO);
    }
}
