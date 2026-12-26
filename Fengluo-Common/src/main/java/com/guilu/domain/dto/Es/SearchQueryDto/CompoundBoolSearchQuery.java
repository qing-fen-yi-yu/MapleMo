package com.guilu.domain.dto.Es.SearchQueryDto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CompoundBoolSearchQuery extends SearchQuery {
    private List<SearchQuery> must;
    private List<SearchQuery> should;
    private List<SearchQuery> mustNot;
    private List<SearchQuery> filter;
    private Integer minimumShouldMatch;
}