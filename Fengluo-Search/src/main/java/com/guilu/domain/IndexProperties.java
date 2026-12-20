package com.guilu.domain;

import com.guilu.utils.CollUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Builder
@Data
@AllArgsConstructor
public class IndexProperties {
    private String index;
    private List<IndexMapping> mapping;

    public static List<IndexMapping> builderMappings(IndexMapping indexMapping){
        return new ArrayList<>(CollUtils.newArrayList(indexMapping));
    }
    public static List<IndexMapping> builderMappings(List<IndexMapping> mapping){
        return  new ArrayList<>(CollUtils.newArrayList(mapping));
    }
    public static List<IndexMapping> buildMappings(IndexMapping indexMapping,IndexMapping... mappings){
        ArrayList<IndexMapping> list = mappings.length == 0 ? new ArrayList<>() : CollUtils.newArrayList(mappings);
        list.add(indexMapping);
        return list;
    }
}
