package com.guilu.domain.dto.Es;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 索引名称与字段映射配置。
 */
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class IndexProperties {
    private String index;
    private List<IndexMapping> mapping;

    public static IndexProperties from(Class<?> clazz) {
        return EsMappingUtils.toIndexProperties(clazz);
    }

    public static IndexProperties from(Object param) {
        return EsMappingUtils.toIndexProperties(param);
    }
}
