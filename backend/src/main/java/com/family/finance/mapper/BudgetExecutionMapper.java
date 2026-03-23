package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.BudgetExecution;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BudgetExecutionMapper extends BaseMapper<BudgetExecution> {

    @Select("SELECT * FROM budget_execution WHERE budget_id = #{budgetId} AND period_start = #{periodStart}")
    BudgetExecution selectByBudgetAndPeriod(@Param("budgetId") Long budgetId, @Param("periodStart") java.time.LocalDate periodStart);
}
