package qut.behindend.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ai.model")
@Data
public class QwenProperties {  // 类名大驼峰规范
    private String apiKey;
    private String modelName;
}