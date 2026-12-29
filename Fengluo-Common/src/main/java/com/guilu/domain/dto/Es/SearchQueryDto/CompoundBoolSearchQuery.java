package com.guilu.domain.dto.Es.SearchQueryDto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * 布尔复合查询（bool）。
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class CompoundBoolSearchQuery extends SearchQuery {
    private List<SearchQuery> must;
    private List<SearchQuery> should;
    private List<SearchQuery> mustNot;
    private List<SearchQuery> filter;
    private Integer minimumShouldMatch;
}
