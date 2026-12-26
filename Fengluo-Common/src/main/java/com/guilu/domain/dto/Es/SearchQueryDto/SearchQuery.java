package com.guilu.domain.dto.Es.SearchQueryDto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.guilu.enums.EsQueryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import java.util.Collection;
import java.util.List;

/**
 * ES 查询基类。
 */
@Data
@SuperBuilder
@NoArgsConstructor
public abstract class SearchQuery {

    /** 查询权重，对应 ES 各查询的 boost 参数 */
    private Float boost;
    // 查询类型
    private EsQueryType queryType;

    /* ==================== 响应处理（排序 / 高亮） ==================== */

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResHandle {

        private List<Sort> sorts;
        private List<HighLight> highLights;

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Sort {
            private String field;
            /** asc / desc */
            private String order;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class HighLight {
            private String field;
            /** 独立高亮查询，对应 ES 的 highlight_query */
            private SearchQuery filter;
            @JsonProperty("pre_tags")
            private Collection<String> preTags;
            @JsonProperty("post_tags")
            private Collection<String> postTags;
            @JsonProperty("require_field_match")
            private Boolean requireFieldMatch;
            // 是否替换高亮字段
            private Boolean replaceHighLight;
        }
    }

    /* ==================== 全文匹配 ==================== */

    /** 命名空间容器，不承载字段 */
    public static class FullMatch {

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Match extends SearchQuery {
            private String field;
            private String value;
            private String analyzer;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class MultiMatch extends SearchQuery {
            private String value;
            private String analyzer;
            private List<String> fields;
        }
    }

    /* ==================== 精确匹配 ==================== */

    /** 命名空间容器，不承载字段 */
    public static class ExactMatch {

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Exists extends SearchQuery {
            private String field;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Ids extends SearchQuery {
            /** 文档 _id 集合 */
            private Collection<String> ids;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Prefix extends SearchQuery {
            private String field;
            private String value;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Range extends SearchQuery {
            private String field;
            //若同时存在(gt&gte)/(lt&lte)，优先采用gt/lt
            /** 大于 */
            private String gt;
            /** 大于等于 */
            private String gte;
            /** 小于 */
            private String lt;
            /** 小于等于 */
            private String lte;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Regexp extends SearchQuery {
            private String field;
            /** 正则表达式 */
            private String regexp;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Term extends SearchQuery {
            private String field;
            private String value;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class Terms extends SearchQuery {
            private String field;
            private Collection<String> values;
        }
    }

    /* ==================== 地理匹配 ==================== */

    /** 命名空间容器，不承载字段 */
    public static class GeoMatch {

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class GeoDistance extends SearchQuery {
            @JsonProperty("geo_field")
            private String geoField;
            private String distance;
            @JsonProperty("geo_point")
            private GeoPoint geoPoint;
        }

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        public static class GeoBox extends SearchQuery {
            @JsonProperty("geo_field")
            private String geoField;
            @JsonProperty("top_left")
            private GeoPoint topLeft;
            @JsonProperty("bottom_right")
            private GeoPoint bottomRight;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class GeoPoint {
            /** 纬度 */
            private Double lat;
            /** 经度 */
            private Double lon;
        }
    }
}