package com.guilu.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.guilu.domain.Result;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Result实体反序列器
 */
@Configuration
public class ResultJacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer resultMixInCustomizer() {
        return builder -> builder.mixIn(Result.class, ResultMixIn.class);
    }
    abstract static class ResultMixIn<T> {
        @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
        ResultMixIn(@JsonProperty("code") Integer code,
                    @JsonProperty("message") String message,
                    @JsonProperty("data") T data) {}
    }
}