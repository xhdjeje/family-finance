package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.PeriodicTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface PeriodicTemplateMapper extends BaseMapper<PeriodicTemplate> {

    @Select("SELECT * FROM periodic_template WHERE family_id = #{familyId} AND status = 1")
    List<PeriodicTemplate> selectByFamilyId(Long familyId);

    @Select("SELECT * FROM periodic_template WHERE next_generate_date = #{date} AND status = 1 AND (end_date IS NULL OR end_date >= #{date})")
    List<PeriodicTemplate> selectDueTemplates(@Param("date") LocalDate date);
}
