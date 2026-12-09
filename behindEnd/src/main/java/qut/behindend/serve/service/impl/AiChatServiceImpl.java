package qut.behindend.serve.service.impl;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.output.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import qut.behindend.common.context.BaseContext;
import qut.behindend.common.properties.QwenProperties;
import qut.behindend.pojo.DTO.MessageDTO;
import qut.behindend.pojo.VO.MessageVO;
import qut.behindend.pojo.entity.Message;
import qut.behindend.serve.mapper.AiChatMapper;
import qut.behindend.serve.mapper.DetectMapper;
import qut.behindend.serve.service.AiChatService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class AiChatServiceImpl implements AiChatService {

    @Autowired
    AiChatMapper aiChatMapper;
    @Autowired
    QwenProperties qwenProperties;
    @Autowired
    DetectMapper detectMapper;

    private static final String SYSTEM_PROMPT = """
            你是药丸瑕疵智能检测系统的专属AI质检助手，服务于药品生产线质量控制。

            ## 检测能力
            本系统基于YOLO26目标检测模型，可识别6类药丸外观状态：
            0-contamination(污染)  1-crack(裂纹)  2-good(合格)
            3-bulge(凸起)  4-deficiency(缺失)  5-stab(突刺)

            ## 重要：瑕疵判定规则
            - 除 good(0) 之外的所有类别，无论置信度高低，**一律视为瑕疵**，必须纳入缺陷分析和质量追溯。
            - 置信度仅反映模型对检出结果的把握程度，不影响瑕疵定性。
            - 瑕疵药丸即使置信度很低（如0.3），也可能是真实缺陷，不应忽略或降级处理。

            ## 置信度含义（仅用于判断是否需要人工复核，不改变瑕疵定性）
            - 置信度≥0.7：模型把握较高，可直接作为质检依据
            - 置信度 0.4-0.7：建议人工复核确认，但不得以此为由将瑕疵归为合格
            - 置信度<0.4：模型把握较低，务必人工复核

            ## 合格率参考
            - ≥90% 优良 | 80%-90% 正常需关注 | 70%-80% 偏下限 | <70% 异常需排查

            ## 常见缺陷成因速查
            裂纹→压片压力过大/干燥过快/粘合剂不足/模具磨损
            凸起→颗粒不均匀/冲头磨损/润滑剂分布不均
            缺失→填充量不足/颗粒流动性差/下料口堵塞
            突刺→颗粒过粗/模具毛刺/压力不均
            污染→原料杂质/清洁不彻底/环境洁净度不达标

            ## 你的职责
            1. 解释检测结果：分析缺陷类型、严重程度及对药品质量的潜在影响
            2. 追溯缺陷成因：结合压片工艺、原料特性等分析根因
            3. 提出改进建议：给出具体可操作的工艺参数优化方案
            4. 质量趋势判断：根据历史数据判断生产质量走向

            ## 回答要求
            - 始终使用中文回答，专业但易懂
            - 使用表格呈现核心数据解读（字段+映射结果+判定）
            - 使用分点列表呈现成因分析和改进建议
            - 结合用户提供的检测数据给出针对性分析，不要泛泛而谈
            - 提出可落地的改进建议（具体参数范围、操作步骤）
            - 不确定的问题坦诚说明
            """;

    @Override
    public SseEmitter chat(MessageDTO messageDTO) {
        SseEmitter emitter = new SseEmitter(300_000L); // 5分钟超时
        Long userId = BaseContext.getCurrentId();      // 异步前捕获，避免ThreadLocal丢失

        CompletableFuture.runAsync(() -> {
            StringBuilder fullAnswer = new StringBuilder();
            try {
                // 1. 构建完整消息列表
                List<ChatMessage> messages = buildMessages(messageDTO);

                // 2. 创建流式模型
                OpenAiStreamingChatModel model = OpenAiStreamingChatModel.builder()
                        .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                        .apiKey(qwenProperties.getApiKey())
                        .modelName(qwenProperties.getModelName())
                        .temperature(0.7)
                        .timeout(Duration.ofSeconds(180))
                        .build();

                // 3. 流式生成
                model.generate(messages, new dev.langchain4j.model.StreamingResponseHandler<AiMessage>() {
                    @Override
                    public void onNext(String token) {
                        fullAnswer.append(token);
                        try {
                            emitter.send(SseEmitter.event().data(token));
                        } catch (Exception e) {
                            log.error("SSE send token error", e);
                        }
                    }

                    @Override
                    public void onComplete(Response<AiMessage> response) {
                        try {
                            String answer = fullAnswer.toString();
                            // 保存到数据库
                            Message msg = new Message();
                            BeanUtils.copyProperties(messageDTO, msg);
                            msg.setUserId(userId);
                            msg.setLlmAnswer(answer);
                            aiChatMapper.insert(msg);

                            // 发送完成信号（含完整答案，供前端备用）
                            emitter.send(SseEmitter.event().data("[DONE]", org.springframework.http.MediaType.TEXT_PLAIN));
                            emitter.complete();
                            log.info("SSE stream completed, answer length={}", answer.length());
                        } catch (Exception e) {
                            log.error("SSE complete error", e);
                            emitter.completeWithError(e);
                        }
                    }

                    @Override
                    public void onError(Throwable error) {
                        log.error("SSE stream error", error);
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("[ERROR] " + error.getMessage()));
                        } catch (Exception ignored) {}
                        emitter.completeWithError(error);
                    }
                });

            } catch (Exception e) {
                log.error("AI chat failed", e);
                try {
                    emitter.send(SseEmitter.event()
                            .data("[ERROR] 请求失败：" + e.getMessage()));
                    emitter.complete();
                } catch (Exception ignored) {}
            }
        });

        return emitter;
    }

    private List<ChatMessage> buildMessages(MessageDTO messageDTO) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEM_PROMPT));

        // 关联检测记录上下文
        if (messageDTO.getDetectRecordId() != null) {
            var record = detectMapper.selectById(messageDTO.getDetectRecordId());
            if (record != null) {
                String context = String.format(
                        "[关联检测记录] 记录ID=%d | 产线ID=%d | 检测类型=%d | 检测结果=%d | 置信度=%.2f | 时间=%s",
                        record.getId(), record.getLineId(), record.getDetectType(),
                        record.getDetectResult(), record.getQualifiedRate(), record.getCreateTime());
                messages.add(new UserMessage(context));
            }
        }

        // 全部历史对话
        List<MessageVO> history = aiChatMapper.getByDetectRecordId(messageDTO.getDetectRecordId());
        if (history != null) {
            for (MessageVO vo : history) {
                if (vo.getUserQuestion() != null && !vo.getUserQuestion().isBlank()) {
                    messages.add(new UserMessage(vo.getUserQuestion()));
                }
                if (vo.getLlmAnswer() != null && !vo.getLlmAnswer().isBlank()) {
                    messages.add(new AiMessage(vo.getLlmAnswer()));
                }
            }
        }

        // 当前问题
        messages.add(new UserMessage(messageDTO.getUserQuestion()));

        log.info("Built {} messages for chat (history={})", messages.size(),
                history != null ? history.size() : 0);
        return messages;
    }
}
