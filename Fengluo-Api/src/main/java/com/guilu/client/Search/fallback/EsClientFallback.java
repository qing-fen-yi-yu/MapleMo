package com.guilu.client.Search.fallback;

import com.guilu.client.Search.EsClient;
import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import com.guilu.utils.CollUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Slf4j
public class EsClientFallback implements FallbackFactory<EsClient> {
    @Override
    public EsClient create(Throwable cause) {
        log.error(cause.getMessage(),cause);
        return new EsClient() {
            @Override
            public Result<Void> insertDoc(String index, String id, Object param) {
                return Result.error("文档插入失败");
            }

            @Override
            public Result<Integer> bulkInsertDoc(String index, Collection<?> params) {
                return Result.success(0);
            }

            @Override
            public Result<String> getDocById(String index, String id) {
                return Result.error("查询文档失败");
            }

            @Override
            public Result<List<String>> getDocsById(String index, Collection<String> ids) {
                return Result.success(CollUtils.emptyList());
            }

            @Override
            public Result<Void> updateDoc(String index, String id, Object param) {
                return Result.error("文档更新失败");
            }

            @Override
            public Result<Void> deleteById(String index, String id) {
                return Result.error("文档删除失败");
            }

            @Override
            public Result<Void> deleteByIds(String index, Collection<String> ids) {
                return Result.error("文档删除失败");
            }

            @Override
            public Result<Map<String, String>> boolSearch(EsSearchDto boolSearchQuery) {
                return Result.success(CollUtils.emptyMap());
            }

            @Override
            public Result<Map<String, String>> scoreSearch(EsSearchDto scoreSearchQuery) {
                return Result.success(CollUtils.emptyMap());
            }

            @Override
            public Result<Map<String, String>> simpleSearch(EsSearchDto searchQuery) {
                return Result.success(CollUtils.emptyMap());
            }

            @Override
            public Result<Void> createIndex(String index, String mapping) {
                return Result.error("索引创建失败");
            }

            @Override
            public Result<Void> createIndex(IndexProperties indexProperties) {
                return Result.error("索引创建失败");
            }

            @Override
            public Result<Void> createIndex(Object param) {
                return Result.error("索引创建失败");
            }

            @Override
            public Result<Boolean> exitedIndex(String index) {
                return Result.error("索引查询失败");
            }

            @Override
            public Result<IndexProperties> getIndexInfo(String index) {
                return Result.error("索引查询失败");
            }

            @Override
            public Result<Void> deleteIndex(String index) {
                return Result.error("索引删除失败");
            }

            @Override
            public Result<Void> deleteIndexs(Collection<String> indexes) {
                return Result.error("索引删除失败");
            }

            @Override
            public Result<Void> increaseIndex(String index, IndexMapping indexMapping) {
                return Result.error("索引新增字段失败");
            }

            @Override
            public Result<Void> increaseIndex(String index, Collection<IndexMapping> indexMapping) {
                return Result.error("索引新增字段失败");
            }

            @Override
            public Result<Void> updateTheIndex(IndexProperties indexProperties) {
                return Result.error("索引更新失败");
            }
        };
    }
}
