package qut.behindend.common.utils;


import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;

// 对标 AliOssUtil，核心：手动写全参构造！
public class QwenUtil {

    private final String apiKey;
    private final String modelName;

    // 手动写全参构造！！！（这是能new的关键）
    public QwenUtil(String apiKey, String modelName) {
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    // 对话方法
    public String chat(String message) {
        ChatLanguageModel model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                .modelName(modelName)
                .build();
        return model.generate(message);
    }
}