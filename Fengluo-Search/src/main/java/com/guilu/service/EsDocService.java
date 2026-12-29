package com.guilu.service;

import com.guilu.domain.dto.Es.SearchQueryDto.CompoundBoolSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.CompoundScoreSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.SearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.RequestException.BadRequestException;
import com.guilu.utils.EsDocSearchUtils;
import com.guilu.utils.EsDocUtils;
import com.guilu.utils.JsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.bulk.BulkItemResponse;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteResponse;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateResponse;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

import static org.elasticsearch.action.DocWriteResponse.Result;

@Slf4j
@Service
public class EsDocService {

    @Resource
    private RestHighLevelClient esClient;
    @Resource
    private EsDocSearchUtils esDocSearchUtils;

    /**
     * 插入/覆盖文档。
     */
    public void insertDoc(String index, String id, Map<String, Object> param) {
        IndexRequest request = EsDocUtils.insertDocRequest(index, param, id);
        IndexResponse indexResponse = execute(() -> EsDocUtils.indexResponse(esClient, request));
        if (!(indexResponse.getResult() == Result.CREATED
                || indexResponse.getResult() == Result.UPDATED)) {
            throw new BadRequestException("文档创建失败");
        }
    }

    /**
     * 按文档 _id 查询
     */
    public String getByDocId(String index, String id) {
        GetRequest docRequest = EsDocUtils.getDocRequest(index, id);
        GetResponse docResponse = execute(() -> EsDocUtils.getDocResponse(esClient, docRequest));
        if (!docResponse.isExists()) {
            return null;
        }
        return docResponse.getSourceAsString();
    }

    /**
     * 更新文档。
     */
    public void updateDoc(String index, String id, Map<String, Object> param) {
        UpdateResponse updateResponse = execute(() -> EsDocUtils.updateResponse(
                esClient,
                EsDocUtils.updateDocRequest(index, id, param)));
        if (updateResponse.getResult() != Result.UPDATED) {
            throw new BadRequestException("更新失败");
        }
    }

    /**
     * 按文档 _id 删除
     */
    public void deleteDocId(String index, String id) {
        DeleteResponse deleteResponse = execute(() -> EsDocUtils.deleteResponse(esClient,
                EsDocUtils.deleteRequest(index, id)));
        if (deleteResponse.getResult() != Result.DELETED) {
            throw new BadDataException("删除doc失败");
        }
    }

    /**
     * 按业务字段 id 批量查询文档。
     */
    public List<String> getDocsById(String index, Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        QueryBuilder queryBuilder = QueryBuilders.termsQuery("id", ids);
        SearchSourceBuilder sourceBuilder = SearchSourceBuilder.searchSource()
                .query(queryBuilder)
                .size(ids.size());
        SearchRequest searchRequest = EsDocUtils.searchRequest(index, sourceBuilder);
        SearchResponse searchResponse = execute(() -> EsDocUtils.searchResponse(esClient, searchRequest));
        List<String> res = new ArrayList<>();
        if (searchResponse != null && searchResponse.getHits() != null) {
            for (SearchHit hit : searchResponse.getHits()) {
                res.add(hit.getSourceAsString());
            }
        }
        return res;
    }

    public void deleteDocIds(String index, Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        BulkRequest bulkRequest = EsDocUtils.bulkDeleteIds(index, ids);
        try {
            BulkResponse bulkResponse = EsDocUtils.bulkResponse(esClient, bulkRequest);
            if (bulkResponse.hasFailures()) {
                for (BulkItemResponse itemResponse : bulkResponse.getItems()) {
                    if (itemResponse.isFailed()) {
                        log.error("删除文档失败, index={}, id={}, reason={}",
                                itemResponse.getIndex(),
                                itemResponse.getId(),
                                itemResponse.getFailureMessage());
                    }
                }
                throw new BadRequestException("批量删除部分失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Map<String, String> searchBool(EsSearchDto boolRequest) {
        if (boolRequest == null) {
            throw new BadRequestException("查询请求不能为空");
        }
        SearchQuery query = boolRequest.getQuery();
        if (!(query instanceof CompoundBoolSearchQuery)) {
            return searchSimple(boolRequest);
        }
        return doSearch(boolRequest, esDocSearchUtils.boolQueryBuilder(query));
    }

    public Map<String, String> searchScore(EsSearchDto scoreRequest) {
        if (scoreRequest == null) {
            throw new BadRequestException("查询请求不能为空");
        }
        SearchQuery query = scoreRequest.getQuery();
        if (!(query instanceof CompoundScoreSearchQuery)) {
            return searchSimple(scoreRequest);
        }
        return doSearch(scoreRequest, esDocSearchUtils.scoreQueryBuilder(query));
    }

    public Map<String, String> searchSimple(EsSearchDto esSearchDtoDto) {
        if (esSearchDtoDto == null) {
            throw new BadRequestException("查询请求不能为空");
        }
        SearchQuery query = esSearchDtoDto.getQuery();
        if (query == null) {
            throw new BadRequestException("查询条件不能为空");
        }
        QueryBuilder queryBuilder = esDocSearchUtils.handleQueryBuilders(query, query.resolveQueryType());
        return doSearch(esSearchDtoDto, queryBuilder);
    }

    /**
     * 三个搜索方法的公共流程：设置 source → 排序/高亮 → 建请求 → 执行 → 转字符串。
     * 唯一变化点 queryBuilder 由调用方传入。
     */
    private Map<String, String> doSearch(EsSearchDto dto, QueryBuilder queryBuilder) {
        if (queryBuilder == null) {
            throw new BadRequestException("查询条件构建失败");
        }
        SearchSourceBuilder sourceBuilder = SearchSourceBuilder.searchSource().query(queryBuilder);
        esDocSearchUtils.toSetSearchBuilderRes(dto, sourceBuilder);

        SearchRequest searchRequest = EsDocUtils.searchRequest(validIndex(dto), sourceBuilder);
        SearchResponse execute = execute(() -> EsDocUtils.searchResponse(esClient, searchRequest));
        return esDocSearchUtils.searchToString(execute, dto.getResHandle());
    }

    private String validIndex(EsSearchDto esSearchDto) {
        String index = esSearchDto.getIndex();
        if (index == null || index.isBlank()) {
            throw new BadRequestException("索引库名称为空");
        }
        return index;
    }

    public Integer bulkInsertDoc(String index, Collection<Map<String, Object>> params) {
        if (params == null || params.isEmpty()) {
            return 0;
        }
        List<IndexRequest> indexRequests = new ArrayList<>(params.size());
        for (Map<String, Object> param : params) {
            if (param == null) {
                continue;
            }
            indexRequests.add(EsDocUtils.insertDocRequest(index, param));
        }
        if (indexRequests.isEmpty()) {
            return 0;
        }
        BulkResponse execute = execute(() -> EsDocUtils.bulkResponse(esClient,
                EsDocUtils.bulkInsertRequest(index, indexRequests)));
        int failed = 0;
        if (execute.hasFailures()) {
            for (BulkItemResponse item : execute.getItems()) {
                if (item.isFailed()) {
                    failed++;
                    log.error("聚合插入操作失败, index:{}, id:{}, type:{}, msg:{}",
                            item.getIndex(),
                            item.getId(),
                            item.getFailure().getType(),
                            item.getFailureMessage());
                }
            }
            log.error("聚合插入部分失败, total:{}, failed:{}, took:{}ms",
                    execute.getItems().length, failed, execute.getTook().millis());
        }
        return indexRequests.size() - failed;
    }

    @FunctionalInterface
    private interface IoSupplier<T> {
        T get() throws IOException;
    }
    private <T> T execute(IoSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (IOException e) {
            throw new RuntimeException("Elasticsearch 操作失败: " + e.getMessage(), e);
        }
    }
}