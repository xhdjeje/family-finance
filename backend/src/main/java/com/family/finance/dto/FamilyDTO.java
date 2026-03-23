package com.family.finance.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class FamilyDTO {

    private Long id;
    private String familyName;
    private Long creatorId;
    private String inviteCode;
    private String description;
    private String avatar;
    private Integer status;
    private List<MemberInfo> members;

    @Data
    public static class MemberInfo {
        private Long id;
        private Long userId;
        private String nickname;
        private String avatar;
        private String role;
        private LocalDateTime joinedAt;
    }
}
