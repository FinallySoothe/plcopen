package com.open.controller;

import com.open.common.R;
import com.open.service.TestCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/6/12 14:10
 * @注释
 */
@RestController
@RequestMapping("/category")
public class CategoryController {
    @Autowired
    private TestCategoryService testCategoryService;
    @GetMapping("/list")
    public Mono<R<List<String>>> showCategoryList() {
        try {
            List<String> list = testCategoryService.getTestCategory();
            if (list != null && list.size()>0) {
                return Mono.just(R.ok(list));
            }
        } catch (Exception e) {
            return Mono.just(R.fail(e.getMessage()));
        }
        return null;
    }

}
