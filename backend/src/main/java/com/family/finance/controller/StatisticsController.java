package com.family.finance.controller;

import com.family.finance.common.Result;
import com.family.finance.security.CustomUserDetailsService;
import com.family.finance.service.TimeSeriesAnalysisService;
import com.family.finance.service.TimeSeriesAnalysisService.TimeGranularity;
import com.family.finance.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final TransactionService transactionService;
    private final CustomUserDetailsService userDetailsService;
    private final TimeSeriesAnalysisService timeSeriesAnalysisService; 

    @GetMapping("/summary")
    public Result<Map<String, Object>> getSummary(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        BigDecimal income = transactionService.sumByType(familyId, "income", startDate, endDate);
        BigDecimal expense = transactionService.sumByType(familyId, "expense", startDate, endDate);

        Map<String, Object> result = new HashMap<>();
        result.put("income", income);
        result.put("expense", expense);
        result.put("balance", income.subtract(expense));
        result.put("startDate", startDate);
        result.put("endDate", endDate);

        return Result.success(result);
    }

    @GetMapping("/trend")
    public Result<List<Map<String, Object>>> getTrend(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(transactionService.sumByDate(familyId, startDate, endDate));
    }

    @GetMapping("/category")
    public Result<List<Map<String, Object>>> getCategory(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(transactionService.sumByCategory(familyId, startDate, endDate));
    }

    @GetMapping("/member")
    public Result<List<Map<String, Object>>> getMember(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(transactionService.sumByMember(familyId, startDate, endDate));
    }

    /**
     * 时间序列聚合分析
     * @param granularity 粒度: daily, weekly, monthly, quarterly, yearly
     */
    @GetMapping("/aggregate")
    public Result<List<Map<String, Object>>> getAggregatedData(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "monthly") String granularity,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(6);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        TimeGranularity timeGranularity = TimeGranularity.valueOf(granularity.toUpperCase());
        return Result.success(timeSeriesAnalysisService.aggregateByGranularity(familyId, startDate, endDate, timeGranularity));
    }

    /**
     * 同比分析
     */
    @GetMapping("/year-over-year")
    public Result<Map<String, Object>> getYearOverYear(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.yearOverYearAnalysis(familyId, startDate, endDate));
    }

    /**
     * 环比分析
     */
    @GetMapping("/month-over-month")
    public Result<Map<String, Object>> getMonthOverMonth(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.monthOverMonthAnalysis(familyId, startDate, endDate));
    }

    /**
     * 异常检测（智能洞察）
     */
    @GetMapping("/anomalies")
    public Result<List<Map<String, Object>>> getAnomalies(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.detectAnomalies(familyId, startDate, endDate));
    }

    /**
     * 消费趋势预测
     */
    @GetMapping("/predict")
    public Result<Map<String, Object>> predictTrend(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "7") int predictDays,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.predictTrend(familyId, startDate, endDate, predictDays));
    }

    /**
     * 综合预测报告
     */
    @GetMapping("/comprehensive-prediction")
    public Result<Map<String, Object>> getComprehensivePrediction(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(3);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.getComprehensivePrediction(familyId, startDate, endDate));
    }

    /**
     * 移动平均对比分析
     * 同时计算SMA/EMA/WMA并返回对比
     */
    @GetMapping("/moving-averages")
    public Result<Map<String, Object>> getMovingAverages(
            @RequestParam Long familyId,
            @RequestParam(defaultValue = "30") int windowDays,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        return Result.success(timeSeriesAnalysisService.compareMovingAverages(familyId, LocalDate.now(), windowDays));
    }

    /**
     * 季节性分析
     * 识别消费的周度/月度模式
     */
    @GetMapping("/seasonality")
    public Result<Map<String, Object>> getSeasonality(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(3);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.analyzeSeasonality(familyId, startDate, endDate));
    }

    /**
     * IQR异常检测
     * 使用四分位距方法检测异常
     */
    @GetMapping("/anomalies-iqr")
    public Result<List<Map<String, Object>>> getAnomaliesWithIQR(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.detectAnomaliesWithIQR(familyId, startDate, endDate));
    }

    /**
     * 综合异常检测
     * 同时使用Z-Score和IQR两种方法
     */
    @GetMapping("/anomalies-comprehensive")
    public Result<Map<String, Object>> getComprehensiveAnomalies(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.detectAnomaliesComprehensive(familyId, startDate, endDate));
    }

    /**
     * Holt-Winters预测
     * 考虑趋势和季节性的时间序列预测
     */
    @GetMapping("/holt-winters")
    public Result<Map<String, Object>> getHoltWintersPrediction(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "7") int seasonLength,
            @RequestParam(defaultValue = "7") int predictDays,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(2);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.holtWintersPredict(familyId, startDate, endDate, seasonLength, predictDays));
    }

    /**
     * 分类预测
     * 按消费分类进行预测
     */
    @GetMapping("/predict-by-category")
    public Result<Map<String, Object>> getPredictByCategory(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "30") int predictDays,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.predictByCategory(familyId, startDate, endDate, predictDays));
    }

    /**
     * 高级预测报告
     * 综合多种算法的全面分析
     */
    @GetMapping("/advanced-prediction")
    public Result<Map<String, Object>> getAdvancedPrediction(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "7") int predictDays,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);

        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(3);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        return Result.success(timeSeriesAnalysisService.getAdvancedPredictionReport(familyId, startDate, endDate, predictDays));
    }
}
