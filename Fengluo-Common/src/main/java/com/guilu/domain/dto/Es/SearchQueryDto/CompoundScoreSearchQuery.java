package com.guilu.domain.dto.Es.SearchQueryDto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 分数复合查询（function_score）。
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class CompoundScoreSearchQuery extends SearchQuery {
    /** 分数计算类型 */
    private ScoreType scoreType;
    /** 多函数加权模式 */
    private BoostMode boostMode;
    /** 多函数得分模式 */
    private ScoreMode scoreMode;
    /** 兼容旧字段：加权值/字段名/随机种子/脚本内容 */
    private String score;
    /** FIELD 类型使用的字段名，优先于 score */
    private String field;
    /** WEIGHT 类型使用的权重，优先于 score */
    private Float weight;
    /** RANDOM 类型使用的种子，优先于 score */
    private String seed;
    /** SCRIPT 类型使用的脚本内容，优先于 score */
    private String script;
    private SearchQuery filter;

    public enum BoostMode {
        REPLACE, SUM, MULTIPLY, AVG, MAX, MIN;

        @JsonCreator
        public static BoostMode from(String value) {
            return enumOf(BoostMode.class, value);
        }
    }

    public enum ScoreType {
        WEIGHT, RANDOM, FIELD, SCRIPT;

        @JsonCreator
        public static ScoreType from(String value) {
            return enumOf(ScoreType.class, value);
        }
    }

    public enum ScoreMode {
        FIRST, AVG, MAX, SUM, MIN, MULTIPLY;

        @JsonCreator
        public static ScoreMode from(String value) {
            return enumOf(ScoreMode.class, value);
        }
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(normalized)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("未知枚举值: " + value);
    }
}
