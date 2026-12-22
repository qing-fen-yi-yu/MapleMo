package com.guilu.domain.dto.Es;

import com.guilu.enums.EsDataType;
import com.guilu.utils.CollUtils;
import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Data
@Builder
public class IndexMapping {
    private String field;
    private EsDataType type;
    private String analyzer;
    private Boolean index;

    public static List<IndexMapping> builderMappings(IndexMapping indexMapping){
        return new ArrayList<>(CollUtils.newArrayList(indexMapping));
    }
    public static List<IndexMapping> builderMappings(Collection<IndexMapping> mapping){
        return  new ArrayList<>(CollUtils.newArrayList(mapping));
    }
    public static List<IndexMapping> buildMappings(IndexMapping... mappings){
        return mappings.length == 0 ? new ArrayList<>() : CollUtils.newArrayList(mappings);
    }
}
