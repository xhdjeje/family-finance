package com.family.finance.controller;

import com.family.finance.common.Result;
import com.family.finance.dto.CreateFamilyRequest;
import com.family.finance.dto.FamilyDTO;
import com.family.finance.service.FamilyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/family")
@RequiredArgsConstructor
public class FamilyController {

    private final FamilyService familyService;
    private final com.family.finance.security.CustomUserDetailsService userDetailsService;

    @GetMapping
    public Result<List<FamilyDTO>> getUserFamilies(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        return Result.success(familyService.getUserFamilies(userId));
    }

    @GetMapping("/{id}")
    public Result<FamilyDTO> getFamily(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        return Result.success(familyService.getFamilyById(id, userId));
    }

    @GetMapping("/{id}/statistics")
    public Result<Map<String, Object>> getFamilyStatistics(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        return Result.success(familyService.getFamilyStatistics(id, userId, startDate, endDate));
    }

    @PostMapping
    public Result<FamilyDTO> createFamily(@Valid @RequestBody CreateFamilyRequest request, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        return Result.success(familyService.createFamily(request, userId));
    }

    @PostMapping("/join")
    public Result<FamilyDTO> joinFamily(@RequestParam String inviteCode, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        return Result.success(familyService.joinFamily(inviteCode, userId));
    }

    @PostMapping("/{id}/leave")
    public Result<Void> leaveFamily(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        familyService.leaveFamily(id, userId);
        return Result.success();
    }

    @DeleteMapping("/{familyId}/members/{memberId}")
    public Result<Void> removeMember(@PathVariable Long familyId, @PathVariable Long memberId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        familyService.removeMember(familyId, memberId, userId);
        return Result.success();
    }

    @PutMapping("/{familyId}/members/{memberId}/role")
    public Result<Void> updateMemberRole(@PathVariable Long familyId, @PathVariable Long memberId, @RequestParam String role, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        familyService.updateMemberRole(familyId, memberId, role, userId);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteFamily(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        familyService.deleteFamily(id, userId);
        return Result.success();
    }
}
