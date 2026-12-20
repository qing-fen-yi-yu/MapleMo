package com.guilu.domain;

import com.guilu.enums.EsDataType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class IndexMapping {
    private String field;
    private EsDataType type;
    private String analyzer;
    private Boolean index;
}
