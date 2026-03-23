package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.Account;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface AccountMapper extends BaseMapper<Account> {

    @Select("SELECT * FROM account WHERE family_id = #{familyId} AND is_archived = 0 ORDER BY sort_order")
    List<Account> selectByFamilyId(Long familyId);

    @Update("UPDATE account SET balance = balance + #{amount} WHERE id = #{id}")
    int updateBalance(@Param("id") Long id, @Param("amount") BigDecimal amount);

    @Update("UPDATE account SET used_credit = used_credit + #{amount} WHERE id = #{id}")
    int updateUsedCredit(@Param("id") Long id, @Param("amount") BigDecimal amount);
}
