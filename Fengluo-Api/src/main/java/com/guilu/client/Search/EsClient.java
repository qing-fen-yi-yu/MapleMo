package com.guilu.client.Search;

import com.guilu.client.Search.fallback.EsClientFallback;
import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@FeignClient(name = "SearchApplication", fallbackFactory = EsClientFallback.class, path = "/maple")
public interface EsClient {
    @PostMapping("/es/doc/insert/doc/{index}/{id}")
    Result<Void> insertDoc(@PathVariable("index") String index, @PathVariable("id") String id,
                           @RequestBody Map<String, Object> param);

    @PostMapping("/es/doc/bulk/insert/{index}")
    Result<Integer> bulkInsertDoc(@PathVariable("index") String index,
                                  @RequestBody Collection<Map<String, Object>> params);

    @GetMapping("/es/doc/getdoc/{index}/{id}")
    Result<String> getDocById(@PathVariable("index") String index, @PathVariable("id") String id);

    @PostMapping("/es/doc/getdocs/{index}")
    Result<List<String>> getDocsById(@PathVariable("index") String index,
                                     @RequestBody Collection<String> ids);

    @PutMapping("/es/doc/update/{index}/{id}")
    Result<Void> updateDoc(@PathVariable("index") String index, @PathVariable("id") String id,
                           @RequestBody Map<String, Object> param);

    @DeleteMapping("/es/doc/delete/{index}/{id}")
    Result<Void> deleteById(@PathVariable("index") String index, @PathVariable("id") String id);

    @DeleteMapping("/es/doc/delete/{index}")
    Result<Void> deleteByIds(@PathVariable("index") String index,
                             @RequestBody Collection<String> ids);

    @PostMapping("/es/doc/search/compound/bool")
    Result<Map<String, String>> boolSearch(@RequestBody EsSearchDto boolSearchQuery);

    @PostMapping("/es/doc/search/compound/score")
    Result<Map<String, String>> scoreSearch(@RequestBody EsSearchDto scoreSearchQuery);

    @PostMapping("/es/doc/search/simple")
    Result<Map<String, String>> simpleSearch(@RequestBody EsSearchDto searchQuery);

    /* ==================== 索引接口 ==================== */

    @PostMapping("/es/index/create/{index}")
    Result<Void> createIndex(@PathVariable("index") String index, @RequestBody String mapping);

    @PostMapping("/es/index/create/properties")
    Result<Void> createIndex(@RequestBody IndexProperties indexProperties);

    @GetMapping("/es/index/exit/{index}")
    Result<Boolean> exitedIndex(@PathVariable("index") String index);

    @GetMapping("/es/index/{index}")
    Result<IndexProperties> getIndexInfo(@PathVariable("index") String index);

    @DeleteMapping("/es/index/{index}")
    Result<Void> deleteIndex(@PathVariable("index") String index);

    @DeleteMapping("/es/index/delete/indexs")
    Result<Void> deleteIndexes(@RequestBody Collection<String> indexes);

    @PutMapping("/es/index/{index}")
    Result<Void> increaseIndex(@PathVariable("index") String index,
                               @RequestBody IndexMapping indexMapping);

    @PutMapping("/es/index/increase/{index}")
    Result<Void> increaseIndex(@PathVariable("index") String index,
                               @RequestBody Collection<IndexMapping> indexMappings);

    @PutMapping("/es/index/update")
    Result<Void> updateTheIndex(@RequestBody IndexProperties indexProperties);
}
