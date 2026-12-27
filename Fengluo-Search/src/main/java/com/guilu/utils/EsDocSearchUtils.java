package com.guilu.utils;

import com.guilu.domain.dto.Es.SearchQueryDto.CompoundBoolSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.CompoundScoreSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.SearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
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
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;

@Component
public class EsDocSearchUtils {
    private final ExecutorService executorService;
    public EsDocSearchUtils(@Qualifier("EsQueryBuilderTP") ExecutorService executorService) {
        this.executorService = executorService;
    }
    /** 处理Search查询Builder */
    public void toSetSearchBuilderRes(EsSearchDto searchQuery, SearchSourceBuilder searchSourceBuilder){
        Integer pageSize = searchQuery.getPageSize();
        Integer current = searchQuery.getCurrent();
        SearchQuery.ResHandle resHandle = searchQuery.getResHandle();
        if(pageSize != null && pageSize > 0){
            searchSourceBuilder.from((current-1)*pageSize);
        }
        if(current != null && current > 0){
            searchSourceBuilder.size(current);
        }
        // 处理文档查询结果
        List<SearchQuery.ResHandle.HighLight> highLights = resHandle.getHighLights();
        List<SearchQuery.ResHandle.Sort> sorts = resHandle.getSorts();
        // 对文档的排序进行处理
        if(CollUtils.isNotEmpty(sorts)){
            for (SearchQuery.ResHandle.Sort sort : sorts) {
                String order = sort.getOrder();
                String field = sort.getField();
                if(order.equals("DESC") || order.equals("desc")){
                    searchSourceBuilder.sort(field, SortOrder.DESC);
                } else if(order.equals("ASC") ||  order.equals("asc")){
                    searchSourceBuilder.sort(field,SortOrder.ASC);
                }
            }
        }
        //处理高亮
        if(CollUtils.isNotEmpty(highLights)){
            for (SearchQuery.ResHandle.HighLight highLight : highLights) {
                String field = highLight.getField();
                Boolean requireFieldMatch = highLight.getRequireFieldMatch();
                Collection<String> preTags = highLight.getPreTags();
                Collection<String> postTags = highLight.getPostTags();
                QueryBuilder filter = handleQueryBuilders(highLight.getFilter(),searchQuery.getQuery().getQueryType());
                searchSourceBuilder.highlighter(
                        new HighlightBuilder()
                                .field(field)
                                .requireFieldMatch(requireFieldMatch)
                                .preTags(preTags.toArray(new String[0]))
                                .postTags(postTags.toArray(new String[0]))
                                .highlightQuery(filter)
                );
            }
        }
    }
    /** 对检索结果进行json字符串拼接 */
    public Map<String, String> searchToString(SearchResponse searchResponse, SearchQuery.ResHandle resHandle) {
        SearchHits hits = searchResponse.getHits();
        if (hits == null || hits.getHits() == null) {
            return CollUtils.emptyMap();
        }
        // 搭建高亮索引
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
            String ansJson = hit.getSourceAsString();

            //命中高亮索引
            Map<String, HighlightField> highlightFields = hit.getHighlightFields();
            if (!highHandle.isEmpty() && highlightFields != null && !highlightFields.isEmpty()) {
                Map<String, Object> sourceMap = hit.getSourceAsMap();
                if (sourceMap == null) {
                    sourceMap = new LinkedHashMap<>();
                } else {
                    sourceMap = new LinkedHashMap<>(sourceMap);
                }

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
                        // 替换模式：用高亮文本覆盖原字段
                        putNestedValue(sourceMap, field, highlighted);
                    } else {
                        // 非替换模式：原字段保留
                        putNestedValue(sourceMap, field + "_highlight", highlighted);
                    }
                }
                ansJson = JsonUtils.createObj().set("source",sourceMap).toJSONString(0);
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

    /** 支持嵌套字段路径 */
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

    /** 将searchQuery设置为对应的QueryBuilder*/
    public QueryBuilder handleQueryBuilders(SearchQuery searchQuery, EsQueryType esQueryType){
        if(searchQuery == null){
            return QueryBuilders.matchAllQuery();
        }
        if(esQueryType == null){
            throw new BadDataException("查询类型禁止为空");
        }
        return switch (esQueryType){
            case SCOREQUERY -> scoreQueryBuilder(searchQuery);
            case BOOLQUERY -> boolQueryBuilder(searchQuery);
            case MATCH -> matchQueryBuilder(searchQuery);
            case EXACT -> exactQueryBuilder(searchQuery);
            case GEO -> geoQueryBuilder(searchQuery);
        };
    }
    public QueryBuilder exactQueryBuilder(SearchQuery searchQuery) {
        if (searchQuery == null) {
            throw new BadDataException("查询条件不能为空");
        }
        QueryBuilder queryBuilder = null;
        // exists
        if (searchQuery instanceof SearchQuery.ExactMatch.Exists exists) {
            queryBuilder = QueryBuilders.existsQuery(exists.getField());
        }

        // ids：按文档 _id 批量查询
        if (searchQuery instanceof SearchQuery.ExactMatch.Ids ids) {
            Collection<String> idList = ids.getIds();
            if (idList == null || idList.isEmpty()) {
                throw new BadDataException("ids 查询的 id 集合不能为空");
            }
            queryBuilder = QueryBuilders.idsQuery().addIds(idList.toArray(new String[0]));
        }

        // prefix
        if (searchQuery instanceof SearchQuery.ExactMatch.Prefix prefix) {
            queryBuilder = QueryBuilders.prefixQuery(prefix.getField(), prefix.getValue());
        }

        // range
        if (searchQuery instanceof SearchQuery.ExactMatch.Range range) {
            RangeQueryBuilder rq = QueryBuilders.rangeQuery(range.getField());
            boolean g = false;
            boolean l = false;
            if(StringUtils.isNotBlank(range.getGt())){
                rq.gt(range.getGt());
                g = true;
            }
            if(StringUtils.isNotBlank(range.getLt())){
                rq.lt(range.getLt());
                l = true;
            }
            if(!g && StringUtils.isNotBlank(range.getGte())){
                rq.gte(range.getGte());
            }
            if(!l && StringUtils.isNotBlank(range.getLte())){
                rq.lte(range.getLte());
            }
            queryBuilder = rq;
        }

        // regexp
        if (searchQuery instanceof SearchQuery.ExactMatch.Regexp regexp) {
            queryBuilder = QueryBuilders.regexpQuery(regexp.getField(), regexp.getRegexp());
        }

        // term
        if (searchQuery instanceof SearchQuery.ExactMatch.Term term) {
            queryBuilder = QueryBuilders.termQuery(term.getField(), term.getValue());
        }

        // terms
        if (searchQuery instanceof SearchQuery.ExactMatch.Terms terms) {
            Collection<String> values = terms.getValues();
            if(values != null && !values.isEmpty()) {
                queryBuilder = QueryBuilders.termsQuery(terms.getField(), values);
            }
        }
        return queryBuilder == null ? null:queryBuilder.boost(searchQuery.getBoost());
    }

    public QueryBuilder geoQueryBuilder(SearchQuery searchQuery){
        QueryBuilder res = null;
        if(searchQuery instanceof SearchQuery.GeoMatch.GeoBox geoBox){
            String geoField = geoBox.getGeoField();
            SearchQuery.GeoMatch.GeoPoint topLeft = geoBox.getTopLeft();
            SearchQuery.GeoMatch.GeoPoint bottomRight = geoBox.getBottomRight();
            res = QueryBuilders.geoBoundingBoxQuery(geoField).setCorners(
                    topLeft.getLat(),topLeft.getLon(),bottomRight.getLat(),bottomRight.getLon());
        }  else if(searchQuery instanceof SearchQuery.GeoMatch.GeoDistance geoDistance){
            String distance = geoDistance.getDistance();
            SearchQuery.GeoMatch.GeoPoint geoPoint = geoDistance.getGeoPoint();
            String geoField = geoDistance.getGeoField();
            res=QueryBuilders.geoDistanceQuery(geoField).distance(distance).point(geoPoint.getLat(),geoPoint.getLon());
        }
        return res != null ? res.boost(searchQuery.getBoost()) : null;
    }
    public QueryBuilder matchQueryBuilder(SearchQuery searchQuery){
        QueryBuilder res = null;
        if(searchQuery instanceof SearchQuery.FullMatch.Match match){
            String field = match.getField();
            String value = match.getValue();
            res = QueryBuilders.matchQuery(field,value);
        } else if(searchQuery instanceof SearchQuery.FullMatch.MultiMatch multiMatch){
            String value = multiMatch.getValue();
            List<String> fields = multiMatch.getFields();
            res = QueryBuilders.multiMatchQuery(value,fields.toArray(new String[0]));
        }
        return res == null ? null: res.boost(searchQuery.getBoost());
    }
    /**布尔类型分数查询构造器*/
    public QueryBuilder boolQueryBuilder(SearchQuery searchQuery){
        if(searchQuery instanceof CompoundBoolSearchQuery boolSearch){
            BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();

            List<SearchQuery> must = boolSearch.getMust();
            List<SearchQuery> should = boolSearch.getShould();
            List<SearchQuery> mustNot = boolSearch.getMustNot();
            List<SearchQuery> filter = boolSearch.getFilter();
            Integer minimumShouldMatch = boolSearch.getMinimumShouldMatch();

            // 使用循环栅栏不断构建
            CountDownLatch countDownLatch = new CountDownLatch(4);
            CompletableFuture.runAsync(()->{
                if(CollUtils.isNotEmpty(must)){
                    for (SearchQuery query : must) {
                        boolQueryBuilder.must(handleQueryBuilders(query,searchQuery.getQueryType()));
                    }
                }
                countDownLatch.countDown();
            },executorService);
            CompletableFuture.runAsync(()->{
                if(CollUtils.isNotEmpty(should)){
                    for (SearchQuery query : should) {
                        boolQueryBuilder.should(handleQueryBuilders(query,searchQuery.getQueryType()));
                    }
                }
                countDownLatch.countDown();
            },executorService);
            CompletableFuture.runAsync(()->{
                if(CollUtils.isNotEmpty(mustNot)){
                    for (SearchQuery query : mustNot) {
                        boolQueryBuilder.mustNot(handleQueryBuilders(query,searchQuery.getQueryType()));
                    }
                }
                countDownLatch.countDown();
            },executorService);
            CompletableFuture.runAsync(()->{
                if(CollUtils.isNotEmpty(filter)){
                    for (SearchQuery query : filter) {
                        boolQueryBuilder.filter(handleQueryBuilders(query,searchQuery.getQueryType()));
                    }
                }
                countDownLatch.countDown();
            },executorService);
            try {
                //阻塞当前进程等待递归构建完成,最多等待5s
                countDownLatch.wait(1000*5);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            boolQueryBuilder.minimumShouldMatch(minimumShouldMatch);
            return boolQueryBuilder.boost(searchQuery.getBoost());
        }
        return null;
    }
    /**   分数复合查询工具类  */
    public QueryBuilder scoreQueryBuilder(SearchQuery searchQuery){
        if(searchQuery instanceof CompoundScoreSearchQuery scoreQuery){
            CompoundScoreSearchQuery.ScoreType scoreType = scoreQuery.getScoreType();
            CompoundScoreSearchQuery.BoostMode boostMode = scoreQuery.getBoostMode();
            String score = scoreQuery.getScore() == null ? "" : scoreQuery.getScore();
            SearchQuery filter = scoreQuery.getFilter();

            QueryBuilder queryBuilder = handleQueryBuilders(filter,filter.getQueryType());
            ScoreFunctionBuilder<?> scoreFunctionBuilder = null;
            // 处理不同类型的加权
            switch (scoreType) {
                case FILED -> scoreFunctionBuilder = ScoreFunctionBuilders.fieldValueFactorFunction(score);
                case RANDOM -> scoreFunctionBuilder = ScoreFunctionBuilders.randomFunction().seed(score);
                case SCRIPT ->  scoreFunctionBuilder = ScoreFunctionBuilders.scriptFunction(score);
                case WEIGHT -> scoreFunctionBuilder = ScoreFunctionBuilders.weightFactorFunction(Float.parseFloat(score));
            }

            FunctionScoreQueryBuilder functionScoreQueryBuilder;
            if(scoreFunctionBuilder != null){
                functionScoreQueryBuilder = QueryBuilders.functionScoreQuery(scoreFunctionBuilder);
            } else{
                if(queryBuilder == null){
                    queryBuilder = QueryBuilders.matchAllQuery();
                }
                functionScoreQueryBuilder = QueryBuilders.functionScoreQuery(queryBuilder);
            }
            // 加权模式
            switch (boostMode){
                case AVG -> functionScoreQueryBuilder.boostMode(CombineFunction.AVG);
                case MAX -> functionScoreQueryBuilder.boostMode(CombineFunction.MAX);
                case MIN -> functionScoreQueryBuilder.boostMode(CombineFunction.MIN);
                case REPLACE -> functionScoreQueryBuilder.boostMode(CombineFunction.REPLACE);
                case SUM -> functionScoreQueryBuilder.boostMode(CombineFunction.SUM);
                case MULTIPLY -> functionScoreQueryBuilder.boostMode(CombineFunction.MULTIPLY);
            }
            //得分模式
            switch (scoreQuery.getScoreMode()){
                case SUM -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.SUM);
                case  MAX -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.MAX);
                case  MIN -> functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.MIN);
                case MULTIPLY ->  functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.MULTIPLY);
                case AVG ->  functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.AVG);
                case FIRST ->  functionScoreQueryBuilder.scoreMode(FunctionScoreQuery.ScoreMode.FIRST);
            }
            // 最后的boost占权比
            return functionScoreQueryBuilder.boost(searchQuery.getBoost());
        }
        return null;
    }
}
