package com.guilu.domain.dto.Es.SearchQueryDto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;


@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CompoundScoreSearchQuery extends SearchQuery {
    //score 查询类型
    private ScoreType scoreType;
    //加权模式
    private BoostMode boostMode;
    // 得分模式
    private ScoreMode scoreMode;
    //分数得分记录
    private String score;
    private SearchQuery filter;

    public enum BoostMode {
        REPLACE, SUM, MULTIPLY, AVG, MAX, MIN
    }
    public enum ScoreType{
        WEIGHT,RANDOM,FILED,SCRIPT;
    }
    public enum ScoreMode{
        FIRST,AVG,MAX,SUM,MIN,MULTIPLY;
    }
}