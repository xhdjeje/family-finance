package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.Budget;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface BudgetMapper extends BaseMapper<Budget> {

    @Select("SELECT * FROM budget WHERE family_id = #{familyId} AND status = 1")
    List<Budget> selectByFamilyId(Long familyId);

    @Select("SELECT * FROM budget WHERE family_id = #{familyId} AND status = 1 AND start_date <= #{date} AND end_date >= #{date}")
    List<Budget> selectActiveBudgets(@Param("familyId") Long familyId, @Param("date") LocalDate date);
}
