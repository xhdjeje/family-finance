package com.family.finance.controller;

import com.family.finance.common.Result;
import com.family.finance.entity.Category;
import com.family.finance.mapper.CategoryMapper;
import com.family.finance.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryMapper categoryMapper;
    private final CustomUserDetailsService userDetailsService;

    @GetMapping
    public Result<List<Category>> getCategories(
            @RequestParam(required = false) Long familyId,
            @RequestParam(required = false) String type,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (familyId == null) {
            familyId = 0L;
        }
        if (type != null) {
            return Result.success(categoryMapper.selectByType(familyId, type));
        }
        return Result.success(categoryMapper.selectAvailableCategories(familyId));
    }

    @PostMapping
    public Result<Category> createCategory(@RequestBody Category category, @RequestParam Long familyId) {
        category.setFamilyId(familyId);
        category.setIsSystem(0);
        category.setStatus(1);
        categoryMapper.insert(category);
        return Result.success(category);
    }

    @PutMapping("/{id}")
    public Result<Category> updateCategory(@PathVariable Long id, @RequestBody Category category) {
        category.setId(id);
        categoryMapper.updateById(category);
        return Result.success(category);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        Category category = categoryMapper.selectById(id);
        if (category.getIsSystem() == 1) {
            return Result.error("系统分类不能删除");
        }
        category.setStatus(0);
        categoryMapper.updateById(category);
        return Result.success();
    }
}
