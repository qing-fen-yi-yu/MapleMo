package com.guilu.utils;

import cn.hutool.json.JSONObject;
import com.guilu.exception.BusinessException.BadDataException;
import org.elasticsearch.action.DocWriteRequest;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.delete.DeleteResponse;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.action.update.UpdateResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.search.builder.SearchSourceBuilder;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
        return new GetRequest(index,id);
    }
    public static GetRequest getDocRequest(String index,Long id){
        return getDocRequest(index,String.valueOf(id));
    }
    /**
     * 更新文档Request
     */
    public static UpdateRequest updateDocRequest(String index,String id){
        if(index == null || index.isBlank()){
            throw new BadDataException("索引库名或文档Id为空");
        }
        return new UpdateRequest(index,id);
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
        SearchSourceBuilder searchSourceBuilder = new SearchSourceBuilder();
        for (QueryBuilder queryBuilder : queryBuilders) {
            searchSourceBuilder.query(queryBuilder);
        }
        return searchRequest(index,searchSourceBuilder);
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
    //聚合导入文档
    public static BulkRequest bulkInsertRequest(String index,IndexRequest... indexRequests){
        return bulkRequest(index,indexRequests);
    }
    //聚合删除文档
    public static BulkRequest bulkDeleteRequest(String index,DeleteRequest... deleteRequests){
        return bulkRequest(index,deleteRequests);
    }
    public static BulkRequest bulkDeleteRequest(String index,String... deleteIds){
        if(index == null || index.isBlank()){
            throw new BadDataException("索引值禁止为空");
        }
        BulkRequest bulkRequest = bulkRequest(index);
        for (String deleteId : deleteIds) {
            bulkRequest.add(deleteRequest(index,deleteId));
        }
        return bulkRequest;
    }
    //聚合更新文档
    public static BulkRequest bulkUpdateRequest(String index,UpdateRequest... updateRequests){
        return bulkRequest(index,updateRequests);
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
    public static BulkResponse bulkResponse(RestHighLevelClient client, BulkRequest bulkRequest,RequestOptions requestOptions) throws IOException {
        return client.bulk(bulkRequest,requestOptions);
    }


    /**
     * 获取类上的所有字段
     */
    private static List<Field> getTheClassField(Class<?> clazz){
        ArrayList<Field> fields = new ArrayList<>();
        while(clazz != null && clazz != Object.class){
            Field[] declaredFields = clazz.getDeclaredFields();
            fields.addAll(Arrays.asList(declaredFields));
            clazz = clazz.getSuperclass();
        }
        return fields;
    }
    /**
     * 根据传入的类转换为对应的json请求字段
     */
    public static JSONObject getParamJson(Object param){
        Class<?> paramClass = param.getClass();
        List<Field> declaredFields = getTheClassField(paramClass);
        JSONObject jsonObject = JsonUtils.createObj();
        for (Field field : declaredFields) {
            field.setAccessible(true);
            try {
                String name = field.getName();
                Object value = field.get(name);
                if(value != null){
                    jsonObject.set(name,value);
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        return jsonObject;
    }
    public static String getParamJsonStr(Object param){
        return getParamJson(param).toJSONString(0);
    }
}
