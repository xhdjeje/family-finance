package com.family.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.family.finance.entity.FamilyMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface FamilyMemberMapper extends BaseMapper<FamilyMember> {

    @Select("SELECT * FROM family_member WHERE family_id = #{familyId} AND status = 1")
    List<FamilyMember> selectByFamilyId(Long familyId);

    @Select("SELECT * FROM family_member WHERE family_id = #{familyId} AND user_id = #{userId} AND status = 1")
    FamilyMember selectByFamilyIdAndUserId(@Param("familyId") Long familyId, @Param("userId") Long userId);

    @Select("SELECT * FROM family_member WHERE user_id = #{userId} AND status = 1")
    List<FamilyMember> selectByUserId(Long userId);

    @Delete("DELETE FROM family_member WHERE family_id = #{familyId}")
    int deleteByFamilyId(Long familyId);
}
