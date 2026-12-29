package com.guilu.domain.dto.Es;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.guilu.enums.EsDataType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 单个索引字段映射。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class IndexMapping {
    private String field;
    private EsDataType type;
    private String analyzer;
    private Boolean index;

    public static List<IndexMapping> builderMappings(IndexMapping indexMapping) {
        List<IndexMapping> mappings = new ArrayList<>(1);
        if (indexMapping != null) {
            mappings.add(indexMapping);
        }
        return mappings;
    }

    public static List<IndexMapping> builderMappings(Collection<IndexMapping> mappings) {
        return mappings == null ? new ArrayList<>() : new ArrayList<>(mappings);
    }

    public static List<IndexMapping> buildMappings(IndexMapping... mappings) {
        return mappings == null || mappings.length == 0 ? new ArrayList<>() : new ArrayList<>(List.of(mappings));
    }
}
