package com.guilu.domain.dto.Es.SearchQueryDto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ES 检索请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class EsSearchDto {
    private String index;
    @Builder.Default
    private Integer current = 1;
    @Builder.Default
    private Integer pageSize = 10;
    private SearchQuery query;
    private SearchQuery.ResHandle resHandle;

    public static EsSearchDto of(String index, SearchQuery query) {
        return EsSearchDto.builder()
                .index(index)
                .query(query)
                .build();
    }
}
