package com.guilu.domain.dto.Es.SearchQueryDto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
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
 * ES 查询 DSL 基类。
 * <p>
 * 使用 {@code kind} 字段区分具体查询类型，便于跨服务 JSON 序列化/反序列化。
 */
@Data
@SuperBuilder
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "kind", visible = false)
@JsonSubTypes({
        @JsonSubTypes.Type(value = CompoundBoolSearchQuery.class, name = "bool"),
        @JsonSubTypes.Type(value = CompoundScoreSearchQuery.class, name = "score"),
        @JsonSubTypes.Type(value = SearchQuery.FullMatch.Match.class, name = "match"),
        @JsonSubTypes.Type(value = SearchQuery.FullMatch.MultiMatch.class, name = "multi_match"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Exists.class, name = "exists"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Ids.class, name = "ids"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Prefix.class, name = "prefix"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Range.class, name = "range"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Regexp.class, name = "regexp"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Term.class, name = "term"),
        @JsonSubTypes.Type(value = SearchQuery.ExactMatch.Terms.class, name = "terms"),
        @JsonSubTypes.Type(value = SearchQuery.GeoMatch.GeoDistance.class, name = "geo_distance"),
        @JsonSubTypes.Type(value = SearchQuery.GeoMatch.GeoBox.class, name = "geo_box")
})
public abstract class SearchQuery {

    /** 查询权重，对应 ES 各查询的 boost 参数 */
    private Float boost;
    /** 查询分类；未显式设置时由具体查询类型推断 */
    private EsQueryType queryType;

    /**
     * 推断当前查询的分类。子类可以覆盖，默认按实例类型判断。
     */
    public EsQueryType resolveQueryType() {
        if (queryType != null) {
            return queryType;
        }
        if (this instanceof CompoundBoolSearchQuery) {
            return EsQueryType.BOOLQUERY;
        }
        if (this instanceof CompoundScoreSearchQuery) {
            return EsQueryType.SCOREQUERY;
        }
        if (this instanceof FullMatch.Match || this instanceof FullMatch.MultiMatch) {
            return EsQueryType.MATCH;
        }
        if (this instanceof ExactMatch.Exists || this instanceof ExactMatch.Ids
                || this instanceof ExactMatch.Prefix || this instanceof ExactMatch.Range
                || this instanceof ExactMatch.Regexp || this instanceof ExactMatch.Term
                || this instanceof ExactMatch.Terms) {
            return EsQueryType.EXACT;
        }
        if (this instanceof GeoMatch.GeoDistance || this instanceof GeoMatch.GeoBox) {
            return EsQueryType.GEO;
        }
        return null;
    }

    /* ==================== DSL 工厂方法 ==================== */

    public static FullMatch.Match match(String field, String value) {
        return FullMatch.Match.builder()
                .field(field)
                .value(value)
                .queryType(EsQueryType.MATCH)
                .build();
    }

    public static FullMatch.MultiMatch multiMatch(String value, String... fields) {
        return FullMatch.MultiMatch.builder()
                .value(value)
                .fields(fields == null ? List.of() : List.of(fields))
                .queryType(EsQueryType.MATCH)
                .build();
    }

    public static ExactMatch.Term term(String field, String value) {
        return ExactMatch.Term.builder()
                .field(field)
                .value(value)
                .queryType(EsQueryType.EXACT)
                .build();
    }

    public static ExactMatch.Terms terms(String field, Collection<String> values) {
        return ExactMatch.Terms.builder()
                .field(field)
                .values(values)
                .queryType(EsQueryType.EXACT)
                .build();
    }

    public static ExactMatch.Range range(String field) {
        return ExactMatch.Range.builder()
                .field(field)
                .queryType(EsQueryType.EXACT)
                .build();
    }

    public static ExactMatch.Prefix prefix(String field, String value) {
        return ExactMatch.Prefix.builder()
                .field(field)
                .value(value)
                .queryType(EsQueryType.EXACT)
                .build();
    }

    public static ExactMatch.Exists exists(String field) {
        return ExactMatch.Exists.builder()
                .field(field)
                .queryType(EsQueryType.EXACT)
                .build();
    }

    public static ExactMatch.Ids ids(Collection<String> ids) {
        return ExactMatch.Ids.builder()
                .ids(ids)
                .queryType(EsQueryType.EXACT)
                .build();
    }

    public static GeoMatch.GeoDistance geoDistance(String geoField, String distance, GeoMatch.GeoPoint point) {
        return GeoMatch.GeoDistance.builder()
                .geoField(geoField)
                .distance(distance)
                .geoPoint(point)
                .queryType(EsQueryType.GEO)
                .build();
    }

    public static GeoMatch.GeoBox geoBox(String geoField, GeoMatch.GeoPoint topLeft, GeoMatch.GeoPoint bottomRight) {
        return GeoMatch.GeoBox.builder()
                .geoField(geoField)
                .topLeft(topLeft)
                .bottomRight(bottomRight)
                .queryType(EsQueryType.GEO)
                .build();
    }

    public static CompoundBoolSearchQuery bool() {
        return CompoundBoolSearchQuery.builder()
                .queryType(EsQueryType.BOOLQUERY)
                .build();
    }

    public static CompoundScoreSearchQuery score() {
        return CompoundScoreSearchQuery.builder()
                .queryType(EsQueryType.SCOREQUERY)
                .build();
    }

    /* ==================== 响应处理（排序 / 高亮） ==================== */

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResHandle {

        private List<Sort> sorts;
        private List<HighLight> highLights;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Sort {
            private String field;
            /** asc / desc */
            private String order;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @JsonIgnoreProperties(ignoreUnknown = true)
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
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Match extends SearchQuery {
            private String field;
            private String value;
            private String analyzer;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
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
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Exists extends SearchQuery {
            private String field;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Ids extends SearchQuery {
            /** 文档 _id 集合 */
            private Collection<String> ids;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Prefix extends SearchQuery {
            private String field;
            private String value;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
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
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Regexp extends SearchQuery {
            private String field;
            /** 正则表达式 */
            private String regexp;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Term extends SearchQuery {
            private String field;
            private String value;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Terms extends SearchQuery {
            private String field;
            private Collection<String> values;
        }
    }

    /* ==================== 地理匹配 ==================== */

    /** 命名空间容器，不承载字段 */
    public static class GeoMatch {

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class GeoDistance extends SearchQuery {
            @JsonProperty("geo_field")
            private String geoField;
            private String distance;
            @JsonProperty("geo_point")
            private GeoPoint geoPoint;
        }

        @Data
        @SuperBuilder
        @NoArgsConstructor
        @AllArgsConstructor
        @EqualsAndHashCode(callSuper = true)
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonIgnoreProperties(ignoreUnknown = true)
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
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class GeoPoint {
            /** 纬度 */
            private Double lat;
            /** 经度 */
            private Double lon;
        }
    }
}
