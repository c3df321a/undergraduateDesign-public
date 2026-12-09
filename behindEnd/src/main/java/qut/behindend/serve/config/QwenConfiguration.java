package qut.behindend.serve.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import qut.behindend.common.properties.QwenProperties;
import qut.behindend.common.utils.QwenUtil;

@Configuration
public class QwenConfiguration {

    // 完全和 OSS 配置类一样！！！
    @Bean
    @ConditionalOnMissingBean
    public QwenUtil qwenUtil(QwenProperties qwenProperties) {
        // 调用工具类的全参构造
        return new QwenUtil(
                qwenProperties.getApiKey(),
                qwenProperties.getModelName()
        );
    }
}