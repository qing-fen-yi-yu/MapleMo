package com.guilu.utils;

import com.guilu.exception.BusinessException.BadDataException;
import org.elasticsearch.action.DocWriteRequest;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.delete.DeleteResponse;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.action.update.UpdateResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.builder.SearchSourceBuilder;

import java.io.IOException;
import java.util.Collection;

import static com.guilu.utils.EsReflectionUtils.getParamJsonStr;

public class EsDocUtils {
    /**
     * 插入文档 Request构建
     */
    public static IndexRequest insertDocRequest(String index){
        if(index == null || index.isBlank()){
            throw new BadDataException("索引库禁止为空");
        }
        return new IndexRequest(index);
    }
    public static IndexRequest insertDocRequest(String index,Object param){
        if(param == null){
            return insertDocRequest(index);
        }
        IndexRequest insertDocRequest = insertDocRequest(index);
        insertDocRequest.source(getParamJsonStr(param), XContentType.JSON);
        return insertDocRequest;
    }
    public static IndexRequest insertDocRequest(String index,Object param,String id) {
        IndexRequest insertDocRequest = insertDocRequest(index, param);
        if(id != null && !id.isBlank()){
            insertDocRequest.id(id);
        }
        return insertDocRequest;
    }
    public static IndexRequest insertDocRequest(String index,Object param,Long id) {
        return insertDocRequest(index,param,String.valueOf(id));
    }
    public static IndexRequest insertDocRequest(String index,String id){
        return insertDocRequest(index,null,id);
    }
    public static IndexRequest insertDocRequest(String index,Long id){
        return insertDocRequest(index,String.valueOf(id));
    }
    /**
     * 根据Id获取文档Request
     */
    public static GetRequest getDocRequest(String index){
        return new GetRequest(index);
    }
    public static GetRequest getDocRequest(String index,String id){
        return new GetRequest(index.toLowerCase(),id);
    }
    public static GetRequest getDocRequest(String index,Long id){
        return getDocRequest(index.toLowerCase(),String.valueOf(id));
    }
    /**
     * 更新文档Request
     */
    public static UpdateRequest updateDocRequest(String index,String id){
        if(index == null || index.isBlank() || id == null || id.isBlank()){
            throw new BadDataException("索引库名或文档Id为空");
        }
        return new UpdateRequest(index.toLowerCase(),id);
    }
    public static UpdateRequest updateDocRequest(String index,String id,Object param){
        UpdateRequest request = updateDocRequest(index, id);
        String paramJsonStr = getParamJsonStr(param);
        request.doc(paramJsonStr);
        return request;
    }
    public static UpdateRequest updateDocRequest(IndexRequest indexRequest){
        return updateDocRequest(indexRequest.index(),indexRequest.id(),indexRequest);
    }
    public static UpdateRequest updateDocRequest(String index,String id,IndexRequest indexRequest){
        if (index == null || index.isBlank() || id == null || id.isBlank()) {
            return updateDocRequest(indexRequest);
        }
        return updateDocRequest(index,id).doc(indexRequest);
    }

    /**
     * 删除文档
     */
    public static DeleteRequest deleteRequest(String index){
        if(index == null || index.isBlank()){
            throw new BadDataException("索引库名为空");
        }
        return new DeleteRequest(index);
    }
    public static DeleteRequest deleteRequest(String index,String id){
        if(id == null || id.isBlank()){
            return deleteRequest(index);
        }
        return new DeleteRequest(index,id);
    }

    /**
     * 查询文档
     */
    public static SearchRequest searchRequest(String index){
        if(index == null || index.isBlank()){
            throw new BadDataException("索引值禁止为空");
        }
        return new SearchRequest(index);
    }
    public static SearchRequest searchRequest(String index, SearchSourceBuilder searchSourceBuilder){
        SearchRequest searchRequest = searchRequest(index);
        if(searchSourceBuilder != null){
            searchRequest.source(searchSourceBuilder);
        }
        return searchRequest;
    }

    public static SearchRequest searchRequest(String index, QueryBuilder... queryBuilders){
        if (queryBuilders == null || queryBuilders.length == 0) {
            return searchRequest(index);
        }
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        if (queryBuilders.length == 1) {
            searchSourceBuilder.query(queryBuilders[0]);
        } else {
            BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
            for (QueryBuilder queryBuilder : queryBuilders) {
                if (queryBuilder != null) {
                    boolQuery.must(queryBuilder);
                }
            }
            searchSourceBuilder.query(boolQuery);
        }
        return searchRequest(index,searchSourceBuilder);
    }
    public static SearchRequest searchRequest(String index, Collection<QueryBuilder> queryBuilders){
        if (queryBuilders == null || queryBuilders.isEmpty()) {
            return searchRequest(index);
        }
        return searchRequest(index,queryBuilders.toArray(new QueryBuilder[0]));
    }

    /**
     * 聚合操作
     */
    public static BulkRequest bulkRequest(String index){
        if(index == null || index.isBlank()){
            throw new BadDataException("index索引库名禁止为空");
        }
        return new BulkRequest(index);
    }
    public static BulkRequest bulkRequest(String index, DocWriteRequest<?>... docWriteRequests){
        BulkRequest bulkRequest = bulkRequest(index);
        for (DocWriteRequest<?> docWriteRequest : docWriteRequests) {
            bulkRequest.add(docWriteRequest);
        }
        return bulkRequest;
    }
    public static BulkRequest bulkRequest(String index, Collection<DocWriteRequest<?>> docWriteRequests){
        return bulkRequest(index,docWriteRequests.toArray(new DocWriteRequest[0]));
    }
    //聚合导入文档
    public static BulkRequest bulkInsertRequest(String index,IndexRequest... indexRequests){
        return bulkRequest(index,indexRequests);
    }
    public static BulkRequest bulkInsertRequest(String index,Collection<IndexRequest> indexRequests){
        return bulkRequest(index,indexRequests.toArray(new IndexRequest[0]));
    }
    //聚合删除文档
    public static BulkRequest bulkDeleteRequest(String index,DeleteRequest... deleteRequests){
        return bulkRequest(index,deleteRequests);
    }
    public  static BulkRequest bulkDeleteRequest(String index,Collection<DeleteRequest> deleteRequests){
        return bulkRequest(index,deleteRequests.toArray(new DeleteRequest[0]));
    }
    public static BulkRequest bulkDeleteIds(String index,String... deleteIds){
        if(index == null || index.isBlank()){
            throw new BadDataException("索引值禁止为空");
        }
        BulkRequest bulkRequest = bulkRequest(index);
        for (String deleteId : deleteIds) {
            bulkRequest.add(deleteRequest(index,deleteId));
        }
        return bulkRequest;
    }
    public static BulkRequest bulkDeleteIds(String index,Collection<String> deleteIds){
        return bulkDeleteIds(index,deleteIds.toArray(new String[0]));
    }
    //聚合更新文档
    public static BulkRequest bulkUpdateRequest(String index,UpdateRequest... updateRequests){
        return bulkRequest(index,updateRequests);
    }
    public static BulkRequest bulkUpdateRequest(String index,Collection<UpdateRequest> updateRequests){
        return bulkRequest(index,updateRequests.toArray(new UpdateRequest[0]));
    }
    /**
     * 请求
     */
    public static IndexResponse indexResponse(RestHighLevelClient client,IndexRequest indexRequest) throws IOException {
        return client.index(indexRequest, RequestOptions.DEFAULT);
    }
    public static UpdateResponse updateResponse(RestHighLevelClient client,UpdateRequest updateRequest) throws IOException {
        return client.update(updateRequest,RequestOptions.DEFAULT);
    }
    public static DeleteResponse deleteResponse(RestHighLevelClient client,DeleteRequest deleteRequest) throws IOException {
        return client.delete(deleteRequest,RequestOptions.DEFAULT);
    }
    public static SearchResponse searchResponse(RestHighLevelClient client, SearchRequest searchRequest) throws IOException {
        return client.search(searchRequest,RequestOptions.DEFAULT);
    }
    public static SearchResponse searchResponse(RestHighLevelClient client, String index,QueryBuilder... queryBuilders) throws IOException {
        return client.search(searchRequest(index,queryBuilders),RequestOptions.DEFAULT);
    }
    public static SearchResponse searchResponse(RestHighLevelClient client, String index,Collection<QueryBuilder> queryBuilders) throws IOException {
        return searchResponse(client,index,queryBuilders.toArray(new QueryBuilder[0]));
    }
    public static BulkResponse bulkResponse(RestHighLevelClient client, BulkRequest bulkRequest) throws IOException {
        return client.bulk(bulkRequest,RequestOptions.DEFAULT);
    }

    public static IndexResponse indexResponse(RestHighLevelClient client,IndexRequest indexRequest,RequestOptions requestOptions) throws IOException {
        return client.index(indexRequest, requestOptions);
    }
    public static UpdateResponse updateResponse(RestHighLevelClient client,UpdateRequest updateRequest,RequestOptions requestOptions) throws IOException {
        return client.update(updateRequest,requestOptions);
    }
    public static DeleteResponse deleteResponse(RestHighLevelClient client,DeleteRequest deleteRequest,RequestOptions requestOptions) throws IOException {
        return client.delete(deleteRequest,requestOptions);
    }
    public static SearchResponse searchResponse(RestHighLevelClient client, SearchRequest searchRequest,RequestOptions requestOptions) throws IOException {
        return client.search(searchRequest,requestOptions);
    }
    public static SearchResponse searchResponse(RestHighLevelClient client, String index,RequestOptions requestOptions,QueryBuilder... queryBuilders) throws IOException {
        return client.search(searchRequest(index,queryBuilders),requestOptions);
    }
    public static SearchResponse searchResponse(RestHighLevelClient client, String index,RequestOptions requestOptions,Collection<QueryBuilder> queryBuilders) throws IOException {
        return searchResponse(client,index,requestOptions,queryBuilders.toArray(new QueryBuilder[0]));
    }
    public static BulkResponse bulkResponse(RestHighLevelClient client, BulkRequest bulkRequest,RequestOptions requestOptions) throws IOException {
        return client.bulk(bulkRequest,requestOptions);
    }

    public static GetResponse getDocResponse(RestHighLevelClient esClient, GetRequest docRequest) throws IOException {
        return esClient.get(docRequest,RequestOptions.DEFAULT);
    }
    public static GetResponse getResponse(RestHighLevelClient esClient, String index,String id) throws IOException {
        return esClient.get(getDocRequest(index,id),RequestOptions.DEFAULT);
    }
    public static GetResponse getResponse(RestHighLevelClient esClient, String index,String id,RequestOptions requestOptions) throws IOException {
        return esClient.get(getDocRequest(index,id),requestOptions);
    }
    public static GetResponse getDocResponse(RestHighLevelClient esClient,GetRequest getRequest,RequestOptions requestOptions) throws IOException {
        return esClient.get(getRequest,requestOptions);
    }
}
