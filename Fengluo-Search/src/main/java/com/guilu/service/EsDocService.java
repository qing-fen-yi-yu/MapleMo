package com.guilu.service;

import com.guilu.domain.dto.Es.SearchQueryDto.CompoundBoolSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.CompoundScoreSearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.SearchQuery;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import com.guilu.exception.BusinessException.BadDataException;
import com.guilu.exception.RequestException.BadRequestException;
import com.guilu.utils.EsDocSearchUtils;
import com.guilu.utils.EsDocUtils;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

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
    public void insertDoc(String index, String id, Object param) {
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
    public void updateDoc(String index, String id, Object param) {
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
        List<QueryBuilder> queryBuilders = new ArrayList<>();
        for (String id : ids) {
            queryBuilders.add(QueryBuilders.termQuery("id", id));
        }
        SearchResponse searchResponse = execute(() ->
                EsDocUtils.searchResponse(esClient, index, queryBuilders));
        List<String> res = new ArrayList<>();
        for (SearchHit hit : searchResponse.getHits()) {
            res.add(hit.getSourceAsString());
        }
        return res;
    }

    private <T> T execute(IoSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (IOException e) {
            throw new RuntimeException("Elasticsearch 操作失败: " + e.getMessage(), e);
        }
    }

    public void deleteDocIds(String index, Collection<String> ids) {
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

    public List<String> searchBool(EsSearchDto boolRequest) {
        SearchQuery query = boolRequest.getQuery();
        if (!(query instanceof CompoundBoolSearchQuery)) {
            return searchSimple(boolRequest);
        }
        return doSearch(boolRequest, esDocSearchUtils.boolQueryBuilder(query));
    }

    public List<String> searchScore(EsSearchDto scoreRequest) {
        SearchQuery query = scoreRequest.getQuery();
        if (!(query instanceof CompoundScoreSearchQuery)) {
            return searchSimple(scoreRequest);
        }
        return doSearch(scoreRequest, esDocSearchUtils.scoreQueryBuilder(query));
    }

    public List<String> searchSimple(EsSearchDto esSearchDtoDto) {
        SearchQuery query = esSearchDtoDto.getQuery();
        if (query == null) {
            throw new BadRequestException("查询条件不能为空");
        }
        QueryBuilder queryBuilder = esDocSearchUtils.handleQueryBuilders(query, query.getQueryType());
        return doSearch(esSearchDtoDto, queryBuilder);
    }

    /**
     * 三个搜索方法的公共流程：设置 source → 排序/高亮 → 建请求 → 执行 → 转字符串。
     * 唯一变化点 queryBuilder 由调用方传入。
     */
    private List<String> doSearch(EsSearchDto dto, QueryBuilder queryBuilder) {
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

    @FunctionalInterface
    private interface IoSupplier<T> {
        T get() throws IOException;
    }
}