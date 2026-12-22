package com.guilu.controller;

import com.guilu.domain.Result;
import com.guilu.domain.dto.Es.IndexMapping;
import com.guilu.domain.dto.Es.IndexProperties;
import com.guilu.service.EsIndexService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

@RestController
@RequestMapping("index/")
public class EsIndexController {
    @Resource
    private EsIndexService esIndexService;

    @PostMapping("/create/{index}")
    public Result<Void> createIndex(@PathVariable String index, @RequestBody String mapping){
        esIndexService.createIndex(index,mapping);
        return Result.success();
    }
    @PostMapping("create")
    public Result<Void> createIndex(@RequestBody IndexProperties indexProperties){
        esIndexService.createIndexByProperties(indexProperties);
        return Result.success();
    }
    @PostMapping("create")
    public Result<Void> createIndex(@RequestBody Object param){
        esIndexService.createIndexByObject(param);
        return Result.success();
    }
    @GetMapping("exit/{index}")
    public Result<Boolean> exitedIndex(@PathVariable String index) throws IOException {
        return Result.success(esIndexService.exitedIndex(index));
    }
    @GetMapping("{index}")
    public Result<IndexProperties> getIndexInfo(@PathVariable String index){
        return Result.success(esIndexService.getIndexInfo(index));
    }
    @DeleteMapping("{index}")
    public Result<Void> deleteIndex(@PathVariable String index){
        esIndexService.deleteIndex(index);
        return Result.success();
    }
    @DeleteMapping("delete/indexs")
    public Result<Void> deleteIndexs(@RequestBody Collection<String> indexes){
        esIndexService.deleteIndexs(indexes);
        return Result.success();
    }

    @PutMapping("{index}")
    public Result<Void> increaseIndex(@PathVariable String index,@RequestBody IndexMapping indexMapping){
        esIndexService.increaseIndex(index,indexMapping);
        return Result.success();
    }
    @PutMapping("increase/{index}")
    public Result<Void> increaseIndex(@PathVariable String index,@RequestBody Collection<IndexMapping> indexMapping){
        esIndexService.increaseIndexMappings(index,indexMapping);
        return Result.success();
    }
    @PutMapping("update")
    public Result<Void> updateTheIndex(@RequestBody IndexProperties indexProperties){
        esIndexService.updateTheIndex(indexProperties);
        return Result.success();
    }
}
