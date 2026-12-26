package com.guilu.domain.dto.Es.SearchQueryDto;

import lombok.Data;

@Data
public class EsSearchDto {
    private String index;
    private Integer current;
    private Integer pageSize;
    private SearchQuery query;
    private SearchQuery.ResHandle resHandle;
}
