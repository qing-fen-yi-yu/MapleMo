package com.guilu.domain.dto.Es;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Builder
@Data
@AllArgsConstructor
public class IndexProperties {
    private String index;
    private List<IndexMapping> mapping;
}
