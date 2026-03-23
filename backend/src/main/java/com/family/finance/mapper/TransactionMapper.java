package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.Transaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface TransactionMapper extends BaseMapper<Transaction> {

    @Select("SELECT IFNULL(SUM(amount), 0) FROM transaction WHERE family_id = #{familyId} AND type = #{type} AND transaction_date BETWEEN #{startDate} AND #{endDate} AND is_deleted = 0")
    BigDecimal sumByTypeAndDateRange(@Param("familyId") Long familyId, @Param("type") String type, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("SELECT t.category_id, c.name as category_name, SUM(t.amount) as total FROM transaction t LEFT JOIN category c ON t.category_id = c.id WHERE t.family_id = #{familyId} AND t.type = 'expense' AND t.transaction_date BETWEEN #{startDate} AND #{endDate} AND t.is_deleted = 0 GROUP BY t.category_id, c.name")
    List<Map<String, Object>> sumByCategory(@Param("familyId") Long familyId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("SELECT COALESCE(t.member_id, t.creator_id) as member_id, u.nickname as member_name, SUM(t.amount) as total FROM transaction t LEFT JOIN user u ON COALESCE(t.member_id, t.creator_id) = u.id WHERE t.family_id = #{familyId} AND t.type = 'expense' AND t.transaction_date BETWEEN #{startDate} AND #{endDate} AND t.is_deleted = 0 GROUP BY COALESCE(t.member_id, t.creator_id), u.nickname")
    List<Map<String, Object>> sumByMember(@Param("familyId") Long familyId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("SELECT DATE_FORMAT(transaction_date, '%Y-%m-%d') as date, type, SUM(amount) as total FROM transaction WHERE family_id = #{familyId} AND transaction_date BETWEEN #{startDate} AND #{endDate} AND is_deleted = 0 GROUP BY DATE_FORMAT(transaction_date, '%Y-%m-%d'), type ORDER BY date")
    List<Map<String, Object>> sumByDate(@Param("familyId") Long familyId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("SELECT IFNULL(SUM(amount), 0) FROM transaction WHERE family_id = #{familyId} AND category_id = #{categoryId} AND type = 'expense' AND transaction_date BETWEEN #{startDate} AND #{endDate} AND is_deleted = 0")
    BigDecimal sumByCategoryAndDateRange(@Param("familyId") Long familyId, @Param("categoryId") Long categoryId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("SELECT IFNULL(SUM(amount), 0) FROM transaction WHERE family_id = #{familyId} AND from_account_id = #{accountId} AND type = 'expense' AND transaction_date BETWEEN #{startDate} AND #{endDate} AND is_deleted = 0")
    BigDecimal sumByAccountAndDateRange(@Param("familyId") Long familyId, @Param("accountId") Long accountId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    /**
     * 获取历史每日支出金额（用于EMA预测）
     */
    @Select("SELECT transaction_date, IFNULL(SUM(amount), 0) as amount FROM transaction WHERE family_id = #{familyId} AND type = 'expense' AND transaction_date BETWEEN #{startDate} AND #{endDate} AND is_deleted = 0 GROUP BY transaction_date ORDER BY transaction_date")
    List<Map<String, Object>> selectDailyExpenseHistory(@Param("familyId") Long familyId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    /**
     * 获取指定分类的历史每日支出
     */
    @Select("SELECT transaction_date, IFNULL(SUM(amount), 0) as amount FROM transaction WHERE family_id = #{familyId} AND category_id = #{categoryId} AND type = 'expense' AND transaction_date BETWEEN #{startDate} AND #{endDate} AND is_deleted = 0 GROUP BY transaction_date ORDER BY transaction_date")
    List<Map<String, Object>> selectDailyExpenseByCategory(@Param("familyId") Long familyId, @Param("categoryId") Long categoryId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
