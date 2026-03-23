package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    @Select("SELECT * FROM category WHERE (family_id IS NULL OR family_id = #{familyId}) AND status = 1 ORDER BY sort_order")
    List<Category> selectAvailableCategories(Long familyId);

    @Select("SELECT * FROM category WHERE (family_id IS NULL OR family_id = #{familyId}) AND type = #{type} AND status = 1 ORDER BY sort_order")
    List<Category> selectByType(@Param("familyId") Long familyId, @Param("type") String type);
}
