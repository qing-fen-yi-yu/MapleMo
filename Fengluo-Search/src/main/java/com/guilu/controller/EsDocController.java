package com.guilu.controller;

import com.guilu.domain.Result;
import com.guilu.service.EsDocService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;

@RestController
@RequestMapping("es/doc")
public class EsDocController {
    @Resource
    private EsDocService esDocService;

    @PostMapping("insert/doc/{index}/{id}")
    public Result<Void> insertDoc(@PathVariable String index,@PathVariable String id, @RequestBody Object param){
        esDocService.insertDoc(index,id,param);
        return Result.success();
    }
    @GetMapping("getdoc/{index}/{id}")
    public Result<String> getDocById(@PathVariable String index,@PathVariable String id){
        return Result.success(esDocService.getByDocId(index,id));
    }
    @PostMapping("getdocs/{index}")
    public Result<List<String>> getDocsById(@PathVariable String index,@RequestBody Collection<String> ids){
        return Result.success(esDocService.getDocsById(index,ids));
    }
    @PutMapping("update/{index}/{id}")
    public Result<Void> updateDoc(@PathVariable String index,@PathVariable String id,@RequestBody Object param){
        esDocService.updateDoc(index,id,param);
        return Result.success();
    }
    @PostMapping("delete/{index}/{id}")
    public Result<Void> deleteById(@PathVariable String index,@PathVariable String id){
        esDocService.deleteDocId(index,id);
        return Result.success();
    }
    @PostMapping("/delete/{index}")
    public Result<Void> deleteByIds(@PathVariable String index,@RequestBody Collection<String> ids){
        esDocService.deleteDocIds(index,ids);
        return Result.success();
    }
}
