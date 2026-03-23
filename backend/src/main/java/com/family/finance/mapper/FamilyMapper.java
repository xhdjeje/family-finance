package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.Family;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FamilyMapper extends BaseMapper<Family> {

    @Select("SELECT * FROM family WHERE invite_code = #{inviteCode}")
    Family selectByInviteCode(String inviteCode);
}
