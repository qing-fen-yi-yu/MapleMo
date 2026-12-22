package com.guilu.utils;

import com.guilu.domain.IndexProperties;
import com.guilu.exception.BusinessException.BadDataException;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.CreateIndexResponse;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.client.indices.GetIndexResponse;
import org.elasticsearch.common.xcontent.XContentType;

import java.io.IOException;
import java.util.Collection;

import static com.guilu.utils.EsReflectionUtils.*;

/**
 * Es索引工具类-暂时不包含异步请求
 */
public class EsIndexUtils {
    /**
     * 创建索引
     */
    public static CreateIndexRequest createIndexRequest(String index){
        if(index == null || index.isBlank()){
            throw new BadDataException("index索引库名称为null");
        }
        return new CreateIndexRequest(index);
    }
    public static CreateIndexRequest createIndexRequest(String index,String mapping){
        return createIndexRequest(index,mapping,XContentType.JSON);
    }
    public static CreateIndexRequest createIndex(Object param){
        return createIndexRequest(getIndexName(param),getIndexMapping(param));
    }
    public static CreateIndexRequest createIndexRequest(String index,String mapping,XContentType contentType){
        CreateIndexRequest indexRequest = createIndexRequest(index);
        if(mapping == null || mapping.isBlank()){
            return indexRequest;
        }
        return createIndexRequest(index).mapping(mapping, contentType);
    }
    public static CreateIndexRequest createIndexRequest(IndexProperties indexProperties){
        String index = indexProperties.getIndex();
        return createIndexRequest(index,getIndexPropertiesJson(indexProperties));
    }

    /**
     * 删除索引
     */
    public static DeleteIndexRequest deleteIndexRequest(String... indexName) {
        return new DeleteIndexRequest(indexName);
    }
    public static DeleteIndexRequest deleteIndexRequest(Collection<String> indexName){
                return new DeleteIndexRequest(
                indexName.toArray(new String[0])
        );
    }
    /**
     * 查询索引
     */
    public static GetIndexRequest getIndexRequest(String... indexName){
        return new GetIndexRequest(indexName);
    }
    public static GetIndexRequest getIndexRequest(Collection<String> indexName){
        return new GetIndexRequest(indexName.toArray(new String[0]));
    }

    /**
     * 请求类
     */
    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, GetIndexRequest indexRequest) throws IOException {
        return client.indices().get(indexRequest, RequestOptions.DEFAULT);
    }
    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client,DeleteIndexRequest deleteIndexRequest) throws IOException {
        return client.indices().delete(deleteIndexRequest, RequestOptions.DEFAULT);
    }
    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, String... indexName) throws IOException {
        return client.indices().get(getIndexRequest(indexName), RequestOptions.DEFAULT);
    }
    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client,String... indexName) throws IOException {
        return client.indices().delete(deleteIndexRequest(indexName), RequestOptions.DEFAULT);
    }
    public static CreateIndexResponse createIndexResponse(RestHighLevelClient client,CreateIndexRequest createIndexRequest) throws IOException {
        return client.indices().create(createIndexRequest, RequestOptions.DEFAULT);
    }

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, GetIndexRequest indexRequest,RequestOptions requestOptions) throws IOException {
        return client.indices().get(indexRequest, requestOptions);
    }
    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client,DeleteIndexRequest deleteIndexRequest,RequestOptions requestOptions) throws IOException {
        return  client.indices().delete(deleteIndexRequest, requestOptions);
    }
    public static GetIndexResponse getIndexResponse(RestHighLevelClient client,RequestOptions requestOptions, String... indexName) throws IOException {
        return client.indices().get(getIndexRequest(indexName), requestOptions);
    }
    public static GetIndexResponse getIndexResponse(RestHighLevelClient client,RequestOptions requestOptions, Collection<String> indexName) throws IOException {
        return  client.indices().get(getIndexRequest(indexName), requestOptions);
    }
    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client,RequestOptions requestOptions,String... indexName) throws IOException {
        return client.indices().delete(deleteIndexRequest(indexName), requestOptions);
    }
    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client,RequestOptions requestOptions,Collection<String> indexName) throws IOException {
        return client.indices().delete(deleteIndexRequest(indexName), requestOptions);
    }
    public static CreateIndexResponse createIndexResponse(RestHighLevelClient client,CreateIndexRequest createIndexRequest,RequestOptions requestOptions) throws IOException {
        return client.indices().create(createIndexRequest,requestOptions);
    }
}
