package com.guilu.client.Search;

import com.guilu.client.Search.fallback.EsClientFallback;
import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.domain.dto.Es.SearchQueryDto.EsSearchDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@FeignClient(name = "SearchApplication",fallbackFactory = EsClientFallback.class)
public interface EsClient {
    @PostMapping("/es/doc/insert/doc/{index}/{id}")
    Result<Void> insertDoc(@PathVariable String index, @PathVariable String id,@RequestBody Object param);
    @GetMapping("getdoc/{index}/{id}")
    Result<String> getDocById(@PathVariable String index,@PathVariable String id);
    @PostMapping("getdocs/{index}")
    Result<List<String>> getDocsById(@PathVariable String index, @RequestBody Collection<String> ids);
    @PutMapping("update/{index}/{id}")
    Result<Void> updateDoc(@PathVariable String index,@PathVariable String id,@RequestBody Object param);
    @DeleteMapping("delete/{index}/{id}")
    Result<Void> deleteById(@PathVariable String index,@PathVariable String id);
    @DeleteMapping("/delete/{index}")
    Result<Void> deleteByIds(@PathVariable String index,@RequestBody Collection<String> ids);
    @PostMapping("/search/compound/bool")
    Result<Map<String, String>> boolSearch(@RequestBody EsSearchDto boolSearchQuery);
    @PostMapping("/search/compound/score")
    Result<Map<String, String>> scoreSearch(@RequestBody EsSearchDto scoreSearchQuery);
    @PostMapping("/search/simple")
    Result<Map<String, String>> simpleSearch(@RequestBody EsSearchDto searchQuery);
    @PostMapping("/create/{index}")
    Result<Void> createIndex(@PathVariable String index, @RequestBody String mapping);
    @PostMapping("create/properties")
    Result<Void> createIndex(@RequestBody IndexProperties indexProperties);
    @PostMapping("create/object")
    Result<Void> createIndex(@RequestBody Object param);
    @GetMapping("exit/{index}")
    Result<Boolean> exitedIndex(@PathVariable String index);
    @GetMapping("{index}")
    Result<IndexProperties> getIndexInfo(@PathVariable String index);
    @DeleteMapping("{index}")
    Result<Void> deleteIndex(@PathVariable String index);
    @DeleteMapping("delete/indexs")
    Result<Void> deleteIndexs(@RequestBody Collection<String> indexes);
    @PutMapping("{index}")
    Result<Void> increaseIndex(@PathVariable String index,@RequestBody IndexMapping indexMapping);
    @PutMapping("increase/{index}")
    Result<Void> increaseIndex(@PathVariable String index,@RequestBody Collection<IndexMapping> indexMapping);
    @PutMapping("update")
    Result<Void> updateTheIndex(@RequestBody IndexProperties indexProperties);
}
