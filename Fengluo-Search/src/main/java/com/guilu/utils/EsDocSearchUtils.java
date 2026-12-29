package com.guilu.utils;

import com.guilu.domain.dto.Es.SearchQueryDto.CompoundBoolSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.CompoundScoreSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import com.guilu.domain.dto.Es.SearchQueryDto.SearchQuery;
import com.guilu.enums.EsQueryType;
import com.guilu.exception.BusinessException.BadDataException;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.common.lucene.search.function.CombineFunction;
import org.elasticsearch.common.lucene.search.function.FunctionScoreQuery;
import org.elasticsearch.common.text.Text;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.RangeQueryBuilder;
import org.elasticsearch.index.query.functionscore.FunctionScoreQueryBuilder;
import org.elasticsearch.index.query.functionscore.ScoreFunctionBuilder;
import org.elasticsearch.index.query.functionscore.ScoreFunctionBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightField;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Component
public class EsDocSearchUtils {

    /**
     * 设置分页、排序与高亮。
     */
    public void toSetSearchBuilderRes(EsSearchDto esSearchDto, SearchSourceBuilder searchSourceBuilder) {
        if (esSearchDto == null || searchSourceBuilder == null) {
            return;
        }
        Integer pageSize = esSearchDto.getPageSize();
        Integer current = esSearchDto.getCurrent();
        if (pageSize != null || current != null) {
            int page = current == null || current < 1 ? 1 : current;
            int size = pageSize == null || pageSize < 1 ? 10 : pageSize;
            searchSourceBuilder.from((page - 1) * size).size(size);
        }

        SearchQuery.ResHandle resHandle = esSearchDto.getResHandle();
        if (resHandle == null) {
            return;
        }
        List<SearchQuery.ResHandle.Sort> sorts = resHandle.getSorts();
        if (CollUtils.isNotEmpty(sorts)) {
            for (SearchQuery.ResHandle.Sort sort : sorts) {
                if (sort == null || StringUtils.isBlank(sort.getField())) {
                    continue;
                }
                String order = sort.getOrder();
                if (order == null || order.equalsIgnoreCase("asc")) {
                    searchSourceBuilder.sort(sort.getField(), SortOrder.ASC);
                } else if (order.equalsIgnoreCase("desc")) {
                    searchSourceBuilder.sort(sort.getField(), SortOrder.DESC);
                } else {
                    throw new BadDataException("不支持的排序方向: " + order);
                }
            }
        }

        List<SearchQuery.ResHandle.HighLight> highLights = resHandle.getHighLights();
        if (CollUtils.isNotEmpty(highLights)) {
            HighlightBuilder highlightBuilder = new HighlightBuilder();
            boolean hasField = false;
            QueryBuilder globalHighlightQuery = null;
            for (SearchQuery.ResHandle.HighLight highLight : highLights) {
                if (highLight == null || StringUtils.isBlank(highLight.getField())) {
                    continue;
                }
                HighlightBuilder.Field field = new HighlightBuilder.Field(highLight.getField());
                if (highLight.getRequireFieldMatch() != null) {
                    field.requireFieldMatch(highLight.getRequireFieldMatch());
                }
                highlightBuilder.field(field);
                hasField = true;
                if (CollUtils.isNotEmpty(highLight.getPreTags())) {
                    highlightBuilder.preTags(highLight.getPreTags().toArray(new String[0]));
                }
                if (CollUtils.isNotEmpty(highLight.getPostTags())) {
                    highlightBuilder.postTags(highLight.getPostTags().toArray(new String[0]));
                }
                if (globalHighlightQuery == null && highLight.getFilter() != null) {
                    globalHighlightQuery = handleQueryBuilders(highLight.getFilter(), null);
                }
            }
            if (hasField) {
                if (globalHighlightQuery != null) {
                    highlightBuilder.highlightQuery(globalHighlightQuery);
                }
                searchSourceBuilder.highlighter(highlightBuilder);
            }
        }
    }

    /**
     * 将检索结果转换为 {文档ID: JSON字符串}。
     */
    public Map<String, String> searchToString(SearchResponse searchResponse, SearchQuery.ResHandle resHandle) {
        if (searchResponse == null) {
            return CollUtils.emptyMap();
        }
        SearchHits hits = searchResponse.getHits();
        if (hits == null || hits.getHits() == null) {
            return CollUtils.emptyMap();
        }
        Map<String, SearchQuery.ResHandle.HighLight> highHandle = new HashMap<>();
        if (resHandle != null && resHandle.getHighLights() != null) {
            for (SearchQuery.ResHandle.HighLight highLight : resHandle.getHighLights()) {
                if (highLight != null && highLight.getField() != null) {
                    highHandle.put(highLight.getField(), highLight);
                }
            }
        }

        Map<String, String> res = new LinkedHashMap<>(hits.getHits().length);
        for (SearchHit hit : hits) {
            Map<String, Object> sourceMap = hit.getSourceAsMap();
            String ansJson = hit.getSourceAsString();
            if (ansJson == null && sourceMap != null) {
                ansJson = JsonUtils.parse(sourceMap).toJSONString(0);
            }

            Map<String, HighlightField> highlightFields = hit.getHighlightFields();
            if (!highHandle.isEmpty() && highlightFields != null && !highlightFields.isEmpty()) {
                Map<String, Object> highlightedSource = sourceMap == null
                        ? new LinkedHashMap<>()
                        : new LinkedHashMap<>(sourceMap);
                for (Map.Entry<String, HighlightField> entry : highlightFields.entrySet()) {
                    String field = entry.getKey();
                    HighlightField hf = entry.getValue();
                    if (hf == null || hf.getFragments() == null || hf.getFragments().length == 0) {
                        continue;
                    }
                    SearchQuery.ResHandle.HighLight hl = highHandle.get(field);
                    boolean replace = hl != null && Boolean.TRUE.equals(hl.getReplaceHighLight());
                    String highlighted = joinFragments(hf);
                    if (replace) {
                        putNestedValue(highlightedSource, field, highlighted);
                    } else {
                        putNestedValue(highlightedSource, field + "_highlight", highlighted);
                    }
                }
                ansJson = JsonUtils.createObj().set("source", highlightedSource).toJSONString(0);
            }
            res.put(hit.getId(), ansJson);
        }
        return res;
    }

    private String joinFragments(HighlightField hf) {
        StringBuilder sb = new StringBuilder();
        for (Text fragment : hf.getFragments()) {
            if (sb.length() > 0) {
                sb.append(" ... ");
            }
            sb.append(fragment.string());
        }
        return sb.toString();
    }

    /**
     * 支持嵌套字段路径。
     */
    @SuppressWarnings("unchecked")
    private void putNestedValue(Map<String, Object> root, String path, Object value) {
        if (path == null || path.isBlank()) {
            return;
        }
        String[] segments = path.split("\\.");
        Map<String, Object> current = root;
        for (int i = 0; i < segments.length - 1; i++) {
            String seg = segments[i];
            Object next = current.get(seg);
            if (!(next instanceof Map)) {
                Map<String, Object> created = new LinkedHashMap<>();
                current.put(seg, created);
                current = created;
            } else {
                current = (Map<String, Object>) next;
            }
        }
        current.put(segments[segments.length - 1], value);
    }

    /**
     * 将 SearchQuery 转换为 QueryBuilder。esQueryType 为空时按查询实例类型推断。
     */
    public QueryBuilder handleQueryBuilders(SearchQuery searchQuery, EsQueryType esQueryType) {
        if (searchQuery == null) {
            return QueryBuilders.matchAllQuery();
        }
        EsQueryType queryType = esQueryType != null ? esQueryType : searchQuery.resolveQueryType();
        if (queryType == null) {
            throw new BadDataException("查询类型禁止为空");
        }
        QueryBuilder builder = switch (queryType) {
            case SCOREQUERY -> scoreQueryBuilder(searchQuery);
            case BOOLQUERY -> boolQueryBuilder(searchQuery);
            case MATCH -> matchQueryBuilder(searchQuery);
            case EXACT -> exactQueryBuilder(searchQuery);
            case GEO -> geoQueryBuilder(searchQuery);
        };
        if (builder == null) {
            throw new BadDataException("不支持的查询条件: " + searchQuery.getClass().getSimpleName());
        }
        return builder;
    }

    public QueryBuilder exactQueryBuilder(SearchQuery searchQuery) {
        if (searchQuery == null) {
            throw new BadDataException("查询条件不能为空");
        }
        QueryBuilder queryBuilder = null;
        if (searchQuery instanceof SearchQuery.ExactMatch.Exists exists) {
            requireNotBlank(exists.getField(), "exists 查询字段不能为空");
            queryBuilder = QueryBuilders.existsQuery(exists.getField());
        } else if (searchQuery instanceof SearchQuery.ExactMatch.Ids ids) {
            Collection<String> idList = ids.getIds();
            if (CollUtils.isEmpty(idList)) {
                throw new BadDataException("ids 查询的 id 集合不能为空");
            }
            queryBuilder = QueryBuilders.idsQuery().addIds(idList.toArray(new String[0]));
        } else if (searchQuery instanceof SearchQuery.ExactMatch.Prefix prefix) {
            requireNotBlank(prefix.getField(), "prefix 查询字段不能为空");
            requireNotBlank(prefix.getValue(), "prefix 查询值不能为空");
            queryBuilder = QueryBuilders.prefixQuery(prefix.getField(), prefix.getValue());
        } else if (searchQuery instanceof SearchQuery.ExactMatch.Range range) {
            requireNotBlank(range.getField(), "range 查询字段不能为空");
            RangeQueryBuilder rq = QueryBuilders.rangeQuery(range.getField());
            boolean hasLower = false;
            boolean hasUpper = false;
            if (StringUtils.isNotBlank(range.getGt())) {
                rq.gt(range.getGt());
                hasLower = true;
            } else if (StringUtils.isNotBlank(range.getGte())) {
                rq.gte(range.getGte());
                hasLower = true;
            }
            if (StringUtils.isNotBlank(range.getLt())) {
                rq.lt(range.getLt());
                hasUpper = true;
            } else if (StringUtils.isNotBlank(range.getLte())) {
                rq.lte(range.getLte());
                hasUpper = true;
            }
            if (!hasLower && !hasUpper) {
                throw new BadDataException("range 查询至少需要一个边界值");
            }
            queryBuilder = rq;
        } else if (searchQuery instanceof SearchQuery.ExactMatch.Regexp regexp) {
            requireNotBlank(regexp.getField(), "regexp 查询字段不能为空");
            requireNotBlank(regexp.getRegexp(), "regexp 查询表达式不能为空");
            queryBuilder = QueryBuilders.regexpQuery(regexp.getField(), regexp.getRegexp());
        } else if (searchQuery instanceof SearchQuery.ExactMatch.Term term) {
            requireNotBlank(term.getField(), "term 查询字段不能为空");
            if (term.getValue() == null) {
                throw new BadDataException("term 查询值不能为空");
            }
            queryBuilder = QueryBuilders.termQuery(term.getField(), term.getValue());
        } else if (searchQuery instanceof SearchQuery.ExactMatch.Terms terms) {
            requireNotBlank(terms.getField(), "terms 查询字段不能为空");
            if (CollUtils.isEmpty(terms.getValues())) {
                throw new BadDataException("terms 查询的值集合不能为空");
            }
            queryBuilder = QueryBuilders.termsQuery(terms.getField(), terms.getValues());
        }
        return applyBoost(queryBuilder, searchQuery);
    }

    public QueryBuilder geoQueryBuilder(SearchQuery searchQuery) {
        if (searchQuery == null) {
            throw new BadDataException("查询条件不能为空");
        }
        QueryBuilder res = null;
        if (searchQuery instanceof SearchQuery.GeoMatch.GeoBox geoBox) {
            requireNotBlank(geoBox.getGeoField(), "geo_box 查询字段不能为空");
            SearchQuery.GeoMatch.GeoPoint topLeft = geoBox.getTopLeft();
            SearchQuery.GeoMatch.GeoPoint bottomRight = geoBox.getBottomRight();
            if (topLeft == null || bottomRight == null) {
                throw new BadDataException("geo_box 查询的左上角和右下角不能为空");
            }
            res = QueryBuilders.geoBoundingBoxQuery(geoBox.getGeoField()).setCorners(
                    topLeft.getLat(), topLeft.getLon(), bottomRight.getLat(), bottomRight.getLon());
        } else if (searchQuery instanceof SearchQuery.GeoMatch.GeoDistance geoDistance) {
            requireNotBlank(geoDistance.getGeoField(), "geo_distance 查询字段不能为空");
            requireNotBlank(geoDistance.getDistance(), "geo_distance 距离不能为空");
            SearchQuery.GeoMatch.GeoPoint geoPoint = geoDistance.getGeoPoint();
            if (geoPoint == null) {
                throw new BadDataException("geo_distance 查询坐标不能为空");
            }
            res = QueryBuilders.geoDistanceQuery(geoDistance.getGeoField())
                    .distance(geoDistance.getDistance())
                    .point(geoPoint.getLat(), geoPoint.getLon());
        }
        return applyBoost(res, searchQuery);
    }

    public QueryBuilder matchQueryBuilder(SearchQuery searchQuery) {
        if (searchQuery == null) {
            throw new BadDataException("查询条件不能为空");
        }
        QueryBuilder res = null;
        if (searchQuery instanceof SearchQuery.FullMatch.Match match) {
            requireNotBlank(match.getField(), "match 查询字段不能为空");
            if (match.getValue() == null) {
                throw new BadDataException("match 查询值不能为空");
            }
            var matchQuery = QueryBuilders.matchQuery(match.getField(), match.getValue());
            if (StringUtils.isNotBlank(match.getAnalyzer())) {
                matchQuery.analyzer(match.getAnalyzer());
            }
            res = matchQuery;
        } else if (searchQuery instanceof SearchQuery.FullMatch.MultiMatch multiMatch) {
            if (multiMatch.getValue() == null) {
                throw new BadDataException("multi_match 查询值不能为空");
            }
            if (CollUtils.isEmpty(multiMatch.getFields())) {
                throw new BadDataException("multi_match 查询字段不能为空");
            }
            var multiQuery = QueryBuilders.multiMatchQuery(
                    multiMatch.getValue(), multiMatch.getFields().toArray(new String[0]));
            if (StringUtils.isNotBlank(multiMatch.getAnalyzer())) {
                multiQuery.analyzer(multiMatch.getAnalyzer());
            }
            res = multiQuery;
        }
        return applyBoost(res, searchQuery);
    }

    /**
     * 布尔复合查询。
     */
    public QueryBuilder boolQueryBuilder(SearchQuery searchQuery) {
        if (!(searchQuery instanceof CompoundBoolSearchQuery boolSearch)) {
            return null;
        }
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        boolean hasClause = false;
        hasClause |= addClauses(boolSearch.getMust(), boolQueryBuilder::must);
        hasClause |= addClauses(boolSearch.getShould(), boolQueryBuilder::should);
        hasClause |= addClauses(boolSearch.getMustNot(), boolQueryBuilder::mustNot);
        hasClause |= addClauses(boolSearch.getFilter(), boolQueryBuilder::filter);
        if (!hasClause) {
            return applyBoost(QueryBuilders.matchAllQuery(), searchQuery);
        }
        if (boolSearch.getMinimumShouldMatch() != null && CollUtils.isNotEmpty(boolSearch.getShould())) {
            boolQueryBuilder.minimumShouldMatch(boolSearch.getMinimumShouldMatch());
        }
        return applyBoost(boolQueryBuilder, searchQuery);
    }

    private boolean addClauses(List<SearchQuery> queries, Consumer<QueryBuilder> consumer) {
        if (CollUtils.isEmpty(queries)) {
            return false;
        }
        boolean added = false;
        for (SearchQuery query : queries) {
            if (query == null) {
                continue;
            }
            consumer.accept(handleQueryBuilders(query, null));
            added = true;
        }
        return added;
    }

    /**
     * 分数复合查询。
     */
    public QueryBuilder scoreQueryBuilder(SearchQuery searchQuery) {
        if (!(searchQuery instanceof CompoundScoreSearchQuery scoreQuery)) {
            return null;
        }
        QueryBuilder filterQuery = scoreQuery.getFilter() == null
                ? QueryBuilders.matchAllQuery()
                : handleQueryBuilders(scoreQuery.getFilter(), null);
        ScoreFunctionBuilder<?> scoreFunctionBuilder = buildScoreFunction(scoreQuery);
        FunctionScoreQueryBuilder functionScoreQueryBuilder = scoreFunctionBuilder == null
                ? new FunctionScoreQueryBuilder(filterQuery)
                : new FunctionScoreQueryBuilder(filterQuery, scoreFunctionBuilder);

        CompoundScoreSearchQuery.BoostMode boostMode = scoreQuery.getBoostMode();
        if (boostMode != null) {
            switch (boostMode) {
                case AVG -> functionScoreQueryBuilder.boostMode(CombineFunction.AVG);
                case MAX -> functionScoreQueryBuilder.boostMode(CombineFunction.MAX);
                case MIN -> functionScoreQueryBuilder.boostMode(CombineFunction.MIN);
                case REPLACE -> functionScoreQueryBuilder.boostMode(CombineFunction.REPLACE);
                case SUM -> functionScoreQueryBuilder.boostMode(CombineFunction.SUM);
                case MULTIPLY -> functionScoreQueryBuilder.boostMode(CombineFunction.MULTIPLY);
            }
        }
        CompoundScoreSearchQuery.ScoreMode scoreMode = scoreQuery.getScoreMode();
        if (scoreMode != null) {
            switch (scoreMode) {
                case SUM -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.SUM);
                case MAX -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.MAX);
                case MIN -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.MIN);
                case MULTIPLY -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.MULTIPLY);
                case AVG -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.AVG);
                case FIRST -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.FIRST);
            }
        }
        return applyBoost(functionScoreQueryBuilder, searchQuery);
    }

    private ScoreFunctionBuilder<?> buildScoreFunction(CompoundScoreSearchQuery query) {
        CompoundScoreSearchQuery.ScoreType scoreType = query.getScoreType();
        if (scoreType == null) {
            throw new BadDataException("分数查询类型不能为空");
        }
        return switch (scoreType) {
            case WEIGHT -> {
                Float weight = query.getWeight();
                if (weight == null) {
                    requireNotBlank(query.getScore(), "weight 查询权重不能为空");
                    weight = Float.parseFloat(query.getScore().trim());
                }
                yield ScoreFunctionBuilders.weightFactorFunction(weight);
            }
            case FIELD -> {
                String field = firstNonBlank(query.getField(), query.getScore());
                requireNotBlank(field, "field_value_factor 查询字段不能为空");
                yield ScoreFunctionBuilders.fieldValueFactorFunction(field);
            }
            case RANDOM -> {
                String seed = firstNonBlank(query.getSeed(), query.getScore());
                yield seed == null
                        ? ScoreFunctionBuilders.randomFunction()
                        : ScoreFunctionBuilders.randomFunction().seed(seed);
            }
            case SCRIPT -> {
                String script = firstNonBlank(query.getScript(), query.getScore());
                requireNotBlank(script, "script 查询脚本不能为空");
                yield ScoreFunctionBuilders.scriptFunction(script);
            }
        };
    }

    private QueryBuilder applyBoost(QueryBuilder builder, SearchQuery query) {
        if (builder != null && query != null && query.getBoost() != null) {
            builder.boost(query.getBoost());
        }
        return builder;
    }

    private static String firstNonBlank(String first, String second) {
        return StringUtils.isNotBlank(first) ? first.trim() : (StringUtils.isNotBlank(second) ? second.trim() : null);
    }

    private static void requireNotBlank(String value, String message) {
        if (StringUtils.isBlank(value)) {
            throw new BadDataException(message);
        }
    }
}
