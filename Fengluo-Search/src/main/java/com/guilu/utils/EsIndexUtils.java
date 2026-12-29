package com.guilu.utils;

import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.exception.BusinessException.BadDataException;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.CreateIndexResponse;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.client.indices.GetIndexResponse;
import org.elasticsearch.client.indices.PutMappingRequest;
import org.elasticsearch.common.xcontent.XContentType;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;

import static com.guilu.utils.EsReflectionUtils.*;

/**
 * Es索引工具类-暂时不包含异步请求
 */
public class EsIndexUtils {

    /* ==================== 创建索引请求 ==================== */

    public static CreateIndexRequest createIndexRequest(String index) {
        if (index == null || index.isBlank()) {
            throw new BadDataException("index索引库名称为null");
        }
        return new CreateIndexRequest(index);
    }

    public static CreateIndexRequest createIndexRequest(String index, String mapping) {
        return createIndexRequest(index, mapping, XContentType.JSON);
    }

    public static CreateIndexRequest createIndexRequest(String index, String mapping, XContentType contentType) {
        CreateIndexRequest indexRequest = createIndexRequest(index);
        if (mapping == null || mapping.isBlank()) {
            return indexRequest;
        }
        return indexRequest.mapping(mapping, contentType);
    }

    public static CreateIndexRequest createIndexRequest(IndexProperties indexProperties) {
        if (indexProperties == null) {
            throw new BadDataException("索引属性不能为空");
        }
        String index = indexProperties.getIndex();
        return createIndexRequest(index, getIndexPropertiesJson(indexProperties));
    }

    /* ==================== 删除索引请求 ==================== */

    public static DeleteIndexRequest deleteIndexRequest(String... indexName) {
        return new DeleteIndexRequest(indexName);
    }

    public static DeleteIndexRequest deleteIndexRequest(Collection<String> indexName) {
        return new DeleteIndexRequest(indexName.toArray(new String[0]));
    }

    /* ==================== 查询索引请求 ==================== */

    public static GetIndexRequest getIndexRequest(String... indexName) {
        return new GetIndexRequest(indexName);
    }

    public static GetIndexRequest getIndexRequest(Collection<String> indexName) {
        return new GetIndexRequest(indexName.toArray(new String[0]));
    }

    /* ==================== 更新 mapping 请求 ==================== */

    public static PutMappingRequest putMappingRequest(String index) {
        if (index == null || index.isBlank()) {
            throw new BadDataException("索引库名为空");
        }
        return new PutMappingRequest(index);
    }

    public static PutMappingRequest updateMappingRequest(String index, String mapping) {
        return updateMappingRequest(index, mapping, XContentType.JSON);
    }

    public static PutMappingRequest updateMappingRequest(String index, String mapping, XContentType contentType) {
        return putMappingRequest(index).source(mapping, contentType);
    }

    public static PutMappingRequest updateMappingRequest(String index, Collection<IndexMapping> indexMappings) {
        return putMappingRequest(index).source(getIndexPropertiesJson(indexMappings), XContentType.JSON);
    }

    public static PutMappingRequest updateMappingRequest(IndexProperties indexProperties) {
        if (indexProperties == null) {
            throw new BadDataException("索引属性不能为空");
        }
        return updateMappingRequest(indexProperties.getIndex(), indexProperties.getMapping());
    }

    public static PutMappingRequest updateMappingRequest(String index, IndexMapping... indexMappings) {
        return updateMappingRequest(index, Arrays.asList(indexMappings));
    }

    /* ==================== 执行请求（默认 RequestOptions） ==================== */

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, String... indexName) throws IOException {
        return getIndexResponse(client, RequestOptions.DEFAULT, indexName);
    }

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, Collection<String> indexName) throws IOException {
        return getIndexResponse(client, RequestOptions.DEFAULT, indexName);
    }

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, GetIndexRequest indexRequest) throws IOException {
        return getIndexResponse(client, indexRequest, RequestOptions.DEFAULT);
    }

    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client, String... indexName) throws IOException {
        return deleteIndexResponse(client, RequestOptions.DEFAULT, indexName);
    }

    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client, Collection<String> indexName) throws IOException {
        return deleteIndexResponse(client, RequestOptions.DEFAULT, indexName);
    }

    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client, DeleteIndexRequest deleteIndexRequest) throws IOException {
        return deleteIndexResponse(client, deleteIndexRequest, RequestOptions.DEFAULT);
    }

    public static CreateIndexResponse createIndexResponse(RestHighLevelClient client, CreateIndexRequest createIndexRequest) throws IOException {
        return createIndexResponse(client, createIndexRequest, RequestOptions.DEFAULT);
    }

    public static AcknowledgedResponse updateIndexResponse(RestHighLevelClient client, PutMappingRequest updateIndexRequest) throws IOException {
        return updateIndexResponse(client, updateIndexRequest, RequestOptions.DEFAULT);
    }

    public static AcknowledgedResponse updateIndexResponse(RestHighLevelClient client, String index, Collection<IndexMapping> indexMappings) throws IOException {
        return updateIndexResponse(client, index, indexMappings, RequestOptions.DEFAULT);
    }

    public static AcknowledgedResponse updateIndexResponse(RestHighLevelClient client, String index, IndexMapping... indexMappings) throws IOException {
        return updateIndexResponse(client, index, RequestOptions.DEFAULT, indexMappings);
    }

    /* ==================== 执行请求（自定义 RequestOptions） ==================== */

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, GetIndexRequest indexRequest, RequestOptions requestOptions) throws IOException {
        return client.indices().get(indexRequest, requestOptions);
    }

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, RequestOptions requestOptions, String... indexName) throws IOException {
        return getIndexResponse(client, getIndexRequest(indexName), requestOptions);
    }

    public static GetIndexResponse getIndexResponse(RestHighLevelClient client, RequestOptions requestOptions, Collection<String> indexName) throws IOException {
        return getIndexResponse(client, getIndexRequest(indexName), requestOptions);
    }

    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client, DeleteIndexRequest deleteIndexRequest, RequestOptions requestOptions) throws IOException {
        return client.indices().delete(deleteIndexRequest, requestOptions);
    }

    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client, RequestOptions requestOptions, String... indexName) throws IOException {
        return deleteIndexResponse(client, deleteIndexRequest(indexName), requestOptions);
    }

    public static AcknowledgedResponse deleteIndexResponse(RestHighLevelClient client, RequestOptions requestOptions, Collection<String> indexName) throws IOException {
        return deleteIndexResponse(client, deleteIndexRequest(indexName), requestOptions);
    }

    public static CreateIndexResponse createIndexResponse(RestHighLevelClient client, CreateIndexRequest createIndexRequest, RequestOptions requestOptions) throws IOException {
        return client.indices().create(createIndexRequest, requestOptions);
    }

    public static AcknowledgedResponse updateIndexResponse(RestHighLevelClient client, PutMappingRequest updateIndexRequest, RequestOptions requestOptions) throws IOException {
        return client.indices().putMapping(updateIndexRequest, requestOptions);
    }

    public static AcknowledgedResponse updateIndexResponse(RestHighLevelClient client, String index, Collection<IndexMapping> indexMappings, RequestOptions requestOptions) throws IOException {
        return updateIndexResponse(client, updateMappingRequest(index, indexMappings), requestOptions);
    }

    public static AcknowledgedResponse updateIndexResponse(RestHighLevelClient client, String index, RequestOptions requestOptions, IndexMapping... indexMappings) throws IOException {
        return updateIndexResponse(client, updateMappingRequest(index, indexMappings), requestOptions);
    }
}