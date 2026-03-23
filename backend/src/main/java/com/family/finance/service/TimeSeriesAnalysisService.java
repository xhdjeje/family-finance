package com.family.finance.service;

import com.family.finance.mapper.TransactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TimeSeriesAnalysisService {

    private final TransactionMapper transactionMapper;

    /**
     * 时间粒度枚举
     */
    public enum TimeGranularity {
        DAILY,      // 日
        WEEKLY,     // 周
        MONTHLY,    // 月
        QUARTERLY,  // 季
        YEARLY      // 年
    }

    /**
     * 时间序列聚合分析
     * @param familyId 家庭ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param granularity 时间粒度
     * @return 聚合后的时间序列数据
     */
    public List<Map<String, Object>> aggregateByGranularity(
            Long familyId, LocalDate startDate, LocalDate endDate, TimeGranularity granularity) {
        
        // 获取原始日粒度数据
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        // 按指定粒度聚合
        return switch (granularity) {
            case DAILY -> rawData;
            case WEEKLY -> aggregateByWeek(rawData);
            case MONTHLY -> aggregateByMonth(rawData);
            case QUARTERLY -> aggregateByQuarter(rawData);
            case YEARLY -> aggregateByYear(rawData);
        };
    }

    /**
     * 按周聚合
     */
    private List<Map<String, Object>> aggregateByWeek(List<Map<String, Object>> rawData) {
        Map<String, BigDecimal> weekMap = new LinkedHashMap<>();
        Map<String, Integer> countMap = new HashMap<>();

        DateTimeFormatter weekFormatter = DateTimeFormatter.ofPattern("yyyy-'W'ww");

        for (Map<String, Object> row : rawData) {
            LocalDate date = parseDate(row.get("transaction_date"));
            if (date == null) continue;

            String weekKey = date.format(weekFormatter);
            BigDecimal amount = parseAmount(row.get("amount"));

            weekMap.merge(weekKey, amount, BigDecimal::add);
            countMap.merge(weekKey, 1, Integer::sum);
        }

        return buildResultList(weekMap, countMap, "week");
    }

    /**
     * 按月聚合
     */
    private List<Map<String, Object>> aggregateByMonth(List<Map<String, Object>> rawData) {
        Map<String, BigDecimal> monthMap = new LinkedHashMap<>();
        Map<String, Integer> countMap = new HashMap<>();

        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM");

        for (Map<String, Object> row : rawData) {
            LocalDate date = parseDate(row.get("transaction_date"));
            if (date == null) continue;

            String monthKey = date.format(monthFormatter);
            BigDecimal amount = parseAmount(row.get("amount"));

            monthMap.merge(monthKey, amount, BigDecimal::add);
            countMap.merge(monthKey, 1, Integer::sum);
        }

        return buildResultList(monthMap, countMap, "month");
    }

    /**
     * 按季度聚合
     */
    private List<Map<String, Object>> aggregateByQuarter(List<Map<String, Object>> rawData) {
        Map<String, BigDecimal> quarterMap = new LinkedHashMap<>();
        Map<String, Integer> countMap = new HashMap<>();

        for (Map<String, Object> row : rawData) {
            LocalDate date = parseDate(row.get("transaction_date"));
            if (date == null) continue;

            int quarter = date.get(IsoFields.QUARTER_OF_YEAR);
            String quarterKey = String.format("%d-Q%d", date.getYear(), quarter);
            BigDecimal amount = parseAmount(row.get("amount"));

            quarterMap.merge(quarterKey, amount, BigDecimal::add);
            countMap.merge(quarterKey, 1, Integer::sum);
        }

        return buildResultList(quarterMap, countMap, "quarter");
    }

    /**
     * 按年聚合
     */
    private List<Map<String, Object>> aggregateByYear(List<Map<String, Object>> rawData) {
        Map<String, BigDecimal> yearMap = new LinkedHashMap<>();
        Map<String, Integer> countMap = new HashMap<>();

        for (Map<String, Object> row : rawData) {
            LocalDate date = parseDate(row.get("transaction_date"));
            if (date == null) continue;

            String yearKey = String.valueOf(date.getYear());
            BigDecimal amount = parseAmount(row.get("amount"));

            yearMap.merge(yearKey, amount, BigDecimal::add);
            countMap.merge(yearKey, 1, Integer::sum);
        }

        return buildResultList(yearMap, countMap, "year");
    }

    /**
     * 同比分析（与去年同期对比）
     */
    public Map<String, Object> yearOverYearAnalysis(Long familyId, LocalDate startDate, LocalDate endDate) {
        // 当前周期数据
        BigDecimal currentPeriod = sumPeriod(familyId, startDate, endDate);
        
        // 去年同期数据
        LocalDate lastYearStart = startDate.minusYears(1);
        LocalDate lastYearEnd = endDate.minusYears(1);
        BigDecimal lastYearPeriod = sumPeriod(familyId, lastYearStart, lastYearEnd);

        return buildComparisonResult(currentPeriod, lastYearPeriod, "yearOverYear");
    }

    /**
     * 环比分析（与上一周期对比）
     */
    public Map<String, Object> monthOverMonthAnalysis(Long familyId, LocalDate startDate, LocalDate endDate) {
        // 当前周期数据
        BigDecimal currentPeriod = sumPeriod(familyId, startDate, endDate);
        
        // 上一周期数据
        Period period = Period.between(startDate, endDate);
        LocalDate lastPeriodEnd = startDate.minusDays(1);
        LocalDate lastPeriodStart = lastPeriodEnd.minus(period);
        BigDecimal lastPeriod = sumPeriod(familyId, lastPeriodStart, lastPeriodEnd);

        return buildComparisonResult(currentPeriod, lastPeriod, "monthOverMonth");
    }

    /**
     * 智能洞察 - 异常检测
     * 使用Z-Score算法检测消费异常
     */
    public List<Map<String, Object>> detectAnomalies(Long familyId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.size() < 7) {
            return Collections.emptyList(); // 数据不足，无法检测
        }

        // 计算均值和标准差
        BigDecimal sum = BigDecimal.ZERO;
        List<BigDecimal> values = new ArrayList<>();

        for (Map<String, Object> row : rawData) {
            BigDecimal amount = parseAmount(row.get("amount"));
            values.add(amount);
            sum = sum.add(amount);
        }

        BigDecimal mean = sum.divide(new BigDecimal(values.size()), 2, RoundingMode.HALF_UP);

        // 计算标准差
        BigDecimal variance = BigDecimal.ZERO;
        for (BigDecimal value : values) {
            BigDecimal diff = value.subtract(mean);
            variance = variance.add(diff.multiply(diff));
        }
        variance = variance.divide(new BigDecimal(values.size()), 2, RoundingMode.HALF_UP);
        BigDecimal stdDev = sqrt(variance, 2);

        // Z-Score检测异常（阈值：2.0）
        List<Map<String, Object>> anomalies = new ArrayList<>();
        for (int i = 0; i < rawData.size(); i++) {
            BigDecimal value = values.get(i);
            if (stdDev.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal zScore = value.subtract(mean).divide(stdDev, 2, RoundingMode.HALF_UP);
                
                if (zScore.abs().compareTo(new BigDecimal("2.0")) > 0) {
                    Map<String, Object> anomaly = new HashMap<>(rawData.get(i));
                    anomaly.put("zScore", zScore);
                    anomaly.put("mean", mean);
                    anomaly.put("stdDev", stdDev);
                    anomaly.put("anomalyType", zScore.compareTo(BigDecimal.ZERO) > 0 ? "high" : "low");
                    anomalies.add(anomaly);
                }
            }
        }

        return anomalies;
    }

    /**
     * 消费趋势预测（简单线性回归）
     */
    public Map<String, Object> predictTrend(Long familyId, LocalDate startDate, LocalDate endDate, int predictDays) {
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.size() < 3) {
            return Map.of("predictedAmount", BigDecimal.ZERO, "confidence", 0.0);
        }

        // 简单线性回归
        int n = rawData.size();
        BigDecimal sumX = BigDecimal.ZERO;
        BigDecimal sumY = BigDecimal.ZERO;
        BigDecimal sumXY = BigDecimal.ZERO;
        BigDecimal sumX2 = BigDecimal.ZERO;

        for (int i = 0; i < n; i++) {
            BigDecimal x = new BigDecimal(i);
            BigDecimal y = parseAmount(rawData.get(i).get("amount"));
            
            sumX = sumX.add(x);
            sumY = sumY.add(y);
            sumXY = sumXY.add(x.multiply(y));
            sumX2 = sumX2.add(x.multiply(x));
        }

        // 计算斜率和截距
        BigDecimal nBD = new BigDecimal(n);
        BigDecimal denominator = nBD.multiply(sumX2).subtract(sumX.multiply(sumX));
        
        if (denominator.compareTo(BigDecimal.ZERO) == 0) {
            return Map.of("predictedAmount", sumY.divide(nBD, 2, RoundingMode.HALF_UP), "confidence", 0.5);
        }

        BigDecimal slope = nBD.multiply(sumXY).subtract(sumX.multiply(sumY))
                .divide(denominator, 4, RoundingMode.HALF_UP);
        BigDecimal intercept = sumY.subtract(slope.multiply(sumX))
                .divide(nBD, 2, RoundingMode.HALF_UP);

        // 预测未来值
        BigDecimal predictedDaily = slope.multiply(new BigDecimal(n + predictDays)).add(intercept);
        predictedDaily = predictedDaily.max(BigDecimal.ZERO); // 不能为负

        // 计算R²确定拟合优度
        BigDecimal meanY = sumY.divide(nBD, 2, RoundingMode.HALF_UP);
        BigDecimal ssTot = BigDecimal.ZERO;
        BigDecimal ssRes = BigDecimal.ZERO;

        for (int i = 0; i < n; i++) {
            BigDecimal y = parseAmount(rawData.get(i).get("amount"));
            BigDecimal yPred = slope.multiply(new BigDecimal(i)).add(intercept);
            ssTot = ssTot.add(y.subtract(meanY).pow(2));
            ssRes = ssRes.add(y.subtract(yPred).pow(2));
        }

        double rSquared = ssTot.compareTo(BigDecimal.ZERO) > 0 ? 
                1.0 - ssRes.divide(ssTot, 4, RoundingMode.HALF_UP).doubleValue() : 0.0;

        return Map.of(
            "predictedDailyAmount", predictedDaily.setScale(2, RoundingMode.HALF_UP),
            "slope", slope.setScale(4, RoundingMode.HALF_UP),
            "intercept", intercept.setScale(2, RoundingMode.HALF_UP),
            "rSquared", Math.max(0.0, Math.min(1.0, rSquared)),
            "confidence", Math.max(0.0, Math.min(1.0, rSquared))
        );
    }

    /**
     * 综合预测报告
     * 包含：本月预测、日均预测、趋势分析、预算建议
     */
    public Map<String, Object> getComprehensivePrediction(Long familyId, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> result = new HashMap<>();
        
        // 1. 获取历史数据
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.size() < 3) {
            result.put("hasEnoughData", false);
            result.put("message", "数据不足，无法进行预测");
            return result;
        }
        result.put("hasEnoughData", true);
        
        // 2. 计算日均支出
        BigDecimal totalExpense = BigDecimal.ZERO;
        for (Map<String, Object> row : rawData) {
            totalExpense = totalExpense.add(parseAmount(row.get("amount")));
        }
        BigDecimal dailyAvg = totalExpense.divide(new BigDecimal(rawData.size()), 2, RoundingMode.HALF_UP);
        result.put("dailyAverage", dailyAvg);
        result.put("totalHistoricalExpense", totalExpense);
        result.put("dataPoints", rawData.size());
        
        // 3. 本月预测
        LocalDate today = LocalDate.now();
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        int remainingDays = (int) java.time.temporal.ChronoUnit.DAYS.between(today, monthEnd);
        
        // 本月已支出
        LocalDate monthStart = today.withDayOfMonth(1);
        BigDecimal currentMonthExpense = transactionMapper.sumByTypeAndDateRange(familyId, "expense", monthStart, today);
        currentMonthExpense = currentMonthExpense != null ? currentMonthExpense : BigDecimal.ZERO;
        
        // 预测本月剩余支出
        BigDecimal predictedRemainingExpense = dailyAvg.multiply(new BigDecimal(remainingDays));
        BigDecimal predictedMonthTotal = currentMonthExpense.add(predictedRemainingExpense);
        
        result.put("currentMonthExpense", currentMonthExpense);
        result.put("remainingDays", remainingDays);
        result.put("predictedRemainingExpense", predictedRemainingExpense.setScale(2, RoundingMode.HALF_UP));
        result.put("predictedMonthTotal", predictedMonthTotal.setScale(2, RoundingMode.HALF_UP));
        
        // 4. 趋势分析 - 线性回归
        Map<String, Object> trendData = predictTrend(familyId, startDate, endDate, 7);
        result.put("trend", trendData);
        
        // 5. 判断趋势方向
        BigDecimal slope = (BigDecimal) trendData.get("slope");
        String trendDirection;
        if (slope.compareTo(new BigDecimal("0.1")) > 0) {
            trendDirection = "increasing";
            result.put("trendMessage", "支出呈上升趋势，建议控制消费");
        } else if (slope.compareTo(new BigDecimal("-0.1")) < 0) {
            trendDirection = "decreasing";
            result.put("trendMessage", "支出呈下降趋势，节约效果良好");
        } else {
            trendDirection = "stable";
            result.put("trendMessage", "支出趋势平稳");
        }
        result.put("trendDirection", trendDirection);
        
        // 6. 预算建议
        BigDecimal suggestedBudget = dailyAvg.multiply(new BigDecimal(30)).multiply(new BigDecimal("1.1"));
        result.put("suggestedMonthlyBudget", suggestedBudget.setScale(2, RoundingMode.HALF_UP));
        result.put("budgetMessage", String.format("建议月度预算: %s（基于日均支出+10%%缓冲）", 
                formatMoney(suggestedBudget)));
        
        return result;
    }
    
    private String formatMoney(BigDecimal value) {
        return "¥" + value.setScale(2, RoundingMode.HALF_UP).toString();
    }

    // ==================== 辅助方法 ====================

    private BigDecimal sumPeriod(Long familyId, LocalDate startDate, LocalDate endDate) {
        BigDecimal sum = transactionMapper.sumByTypeAndDateRange(familyId, "expense", startDate, endDate);
        return sum != null ? sum : BigDecimal.ZERO;
    }

    private LocalDate parseDate(Object obj) {
        if (obj == null) return null;
        if (obj instanceof LocalDate) return (LocalDate) obj;
        if (obj instanceof java.sql.Date) return ((java.sql.Date) obj).toLocalDate();
        if (obj instanceof String) return LocalDate.parse((String) obj);
        return null;
    }

    private BigDecimal parseAmount(Object obj) {
        if (obj == null) return BigDecimal.ZERO;
        if (obj instanceof BigDecimal) return (BigDecimal) obj;
        if (obj instanceof Number) return new BigDecimal(obj.toString());
        return BigDecimal.ZERO;
    }

    private List<Map<String, Object>> buildResultList(Map<String, BigDecimal> valueMap, Map<String, Integer> countMap, String periodType) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : valueMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("period", entry.getKey());
            item.put("amount", entry.getValue());
            item.put("count", countMap.getOrDefault(entry.getKey(), 0));
            item.put("periodType", periodType);
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> buildComparisonResult(BigDecimal current, BigDecimal previous, String type) {
        BigDecimal change = current.subtract(previous);
        BigDecimal changeRate = BigDecimal.ZERO;
        
        if (previous.compareTo(BigDecimal.ZERO) != 0) {
            changeRate = change.divide(previous.abs(), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
        }

        return Map.of(
            "currentPeriod", current,
            "previousPeriod", previous,
            "change", change,
            "changeRate", changeRate.setScale(2, RoundingMode.HALF_UP),
            "type", type
        );
    }

    /**
     * 平方根计算（牛顿迭代法）
     */
    private BigDecimal sqrt(BigDecimal value, int scale) {
        if (value.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        
        BigDecimal x0 = new BigDecimal(Math.sqrt(value.doubleValue()));
        BigDecimal x1;
        BigDecimal two = new BigDecimal(2);
        
        do {
            x1 = x0.add(value.divide(x0, scale, RoundingMode.HALF_UP))
                    .divide(two, scale, RoundingMode.HALF_UP);
            if (x0.subtract(x1).abs().compareTo(BigDecimal.valueOf(0.0001)) < 0) {
                break;
            }
            x0 = x1;
        } while (true);
        
        return x1;
    }

    // ==================== 移动平均算法 ====================

    /**
     * 简单移动平均 (SMA - Simple Moving Average)
     * 计算过去 N 天的简单算术平均值
     * @param familyId 家庭ID
     * @param endDate 结束日期
     * @param windowDays 窗口天数
     * @return SMA结果
     */
    public Map<String, Object> calculateSMA(Long familyId, LocalDate endDate, int windowDays) {
        LocalDate startDate = endDate.minusDays(windowDays - 1);
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.isEmpty()) {
            return Map.of("sma", BigDecimal.ZERO, "dataPoints", 0, "windowDays", windowDays);
        }
        
        BigDecimal sum = BigDecimal.ZERO;
        for (Map<String, Object> row : rawData) {
            sum = sum.add(parseAmount(row.get("amount")));
        }
        
        BigDecimal sma = sum.divide(new BigDecimal(rawData.size()), 2, RoundingMode.HALF_UP);
        
        return Map.of(
            "sma", sma,
            "sum", sum,
            "dataPoints", rawData.size(),
            "windowDays", windowDays,
            "algorithm", "SMA"
        );
    }

    /**
     * 指数移动平均 (EMA - Exponential Moving Average)
     * 给近期数据更高的权重
     * @param familyId 家庭ID
     * @param endDate 结束日期
     * @param windowDays 窗口天数
     * @param alpha 平滑系数 (0-1)，默认2/(windowDays+1)
     * @return EMA结果
     */
    public Map<String, Object> calculateEMA(Long familyId, LocalDate endDate, int windowDays, BigDecimal alpha) {
        LocalDate startDate = endDate.minusDays(windowDays * 2); // 获取更多数据用于初始化
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        // 如果未指定 alpha，使用标准公式
        if (alpha == null || alpha.compareTo(BigDecimal.ZERO) <= 0) {
            alpha = new BigDecimal(2.0 / (windowDays + 1)).setScale(4, RoundingMode.HALF_UP);
        }
        
        if (rawData.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("ema", BigDecimal.ZERO);
            result.put("dataPoints", 0);
            result.put("alpha", alpha);
            result.put("windowDays", windowDays);
            result.put("algorithm", "EMA");
            return result;
        }
        
        BigDecimal ema = parseAmount(rawData.get(0).get("amount")); // 用第一个值初始化
        
        for (int i = 1; i < rawData.size(); i++) {
            BigDecimal current = parseAmount(rawData.get(i).get("amount"));
            // EMA(t) = α × Price(t) + (1 - α) × EMA(t-1)
            ema = alpha.multiply(current)
                    .add(BigDecimal.ONE.subtract(alpha).multiply(ema))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        
        return Map.of(
            "ema", ema,
            "dataPoints", rawData.size(),
            "alpha", alpha,
            "windowDays", windowDays,
            "algorithm", "EMA"
        );
    }

    /**
     * 加权移动平均 (WMA - Weighted Moving Average)
     * 线性递减权重，最近的数据权重最高
     * @param familyId 家庭ID
     * @param endDate 结束日期
     * @param windowDays 窗口天数
     * @return WMA结果
     */
    public Map<String, Object> calculateWMA(Long familyId, LocalDate endDate, int windowDays) {
        LocalDate startDate = endDate.minusDays(windowDays - 1);
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.isEmpty()) {
            return Map.of("wma", BigDecimal.ZERO, "dataPoints", 0, "windowDays", windowDays);
        }
        
        // 权重和 = 1+2+3+...+n = n*(n+1)/2
        int n = rawData.size();
        int weightSum = n * (n + 1) / 2;
        
        BigDecimal weightedSum = BigDecimal.ZERO;
        for (int i = 0; i < n; i++) {
            int weight = i + 1; // 权重从1递增到n
            BigDecimal value = parseAmount(rawData.get(i).get("amount"));
            weightedSum = weightedSum.add(value.multiply(new BigDecimal(weight)));
        }
        
        BigDecimal wma = weightedSum.divide(new BigDecimal(weightSum), 2, RoundingMode.HALF_UP);
        
        return Map.of(
            "wma", wma,
            "dataPoints", n,
            "windowDays", windowDays,
            "weightSum", weightSum,
            "algorithm", "WMA"
        );
    }

    /**
     * 多算法对比预测
     * 同时计算SMA/EMA/WMA并返回对比结果
     */
    public Map<String, Object> compareMovingAverages(Long familyId, LocalDate endDate, int windowDays) {
        Map<String, Object> sma = calculateSMA(familyId, endDate, windowDays);
        Map<String, Object> ema = calculateEMA(familyId, endDate, windowDays, null);
        Map<String, Object> wma = calculateWMA(familyId, endDate, windowDays);
        
        // 计算平均值作为综合预测
        BigDecimal smaVal = (BigDecimal) sma.get("sma");
        BigDecimal emaVal = (BigDecimal) ema.get("ema");
        BigDecimal wmaVal = (BigDecimal) wma.get("wma");
        
        BigDecimal avgPrediction = smaVal.add(emaVal).add(wmaVal)
                .divide(new BigDecimal(3), 2, RoundingMode.HALF_UP);
        
        return Map.of(
            "sma", sma,
            "ema", ema,
            "wma", wma,
            "avgPrediction", avgPrediction,
            "windowDays", windowDays,
            "recommendation", selectBestAlgorithm(smaVal, emaVal, wmaVal)
        );
    }

    private String selectBestAlgorithm(BigDecimal sma, BigDecimal ema, BigDecimal wma) {
        // 基于数据特征推荐算法
        BigDecimal avg = sma.add(ema).add(wma).divide(new BigDecimal(3), 2, RoundingMode.HALF_UP);
        BigDecimal smaDeviation = sma.subtract(avg).abs();
        BigDecimal emaDeviation = ema.subtract(avg).abs();
        BigDecimal wmaDeviation = wma.subtract(avg).abs();
        
        // 偏差最小的更稳定
        if (smaDeviation.compareTo(emaDeviation) <= 0 && smaDeviation.compareTo(wmaDeviation) <= 0) {
            return "SMA - 数据较稳定，适合简单平均";
        } else if (wmaDeviation.compareTo(emaDeviation) < 0) {
            return "WMA - 近期趋势明显，适合加权平均";
        } else {
            return "EMA - 数据有波动，适合指数平滑";
        }
    }

    // ==================== 异常检测算法 ====================

    /**
     * IQR四分位异常检测
     * 使用四分位距 (Interquartile Range) 检测异常值
     * 异常判定: value < Q1 - 1.5*IQR 或 value > Q3 + 1.5*IQR
     */
    public List<Map<String, Object>> detectAnomaliesWithIQR(Long familyId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.size() < 4) {
            return Collections.emptyList();
        }
        
        // 提取并排序金额
        List<BigDecimal> sortedValues = rawData.stream()
                .map(row -> parseAmount(row.get("amount")))
                .sorted()
                .toList();
        
        int n = sortedValues.size();
        BigDecimal q1 = sortedValues.get(n / 4);
        BigDecimal q3 = sortedValues.get(3 * n / 4);
        BigDecimal iqr = q3.subtract(q1);
        
        // IQR边界
        BigDecimal lowerBound = q1.subtract(iqr.multiply(new BigDecimal("1.5")));
        BigDecimal upperBound = q3.add(iqr.multiply(new BigDecimal("1.5")));
        
        List<Map<String, Object>> anomalies = new ArrayList<>();
        for (Map<String, Object> row : rawData) {
            BigDecimal value = parseAmount(row.get("amount"));
            
            if (value.compareTo(lowerBound) < 0 || value.compareTo(upperBound) > 0) {
                Map<String, Object> anomaly = new HashMap<>(row);
                anomaly.put("q1", q1);
                anomaly.put("q3", q3);
                anomaly.put("iqr", iqr);
                anomaly.put("lowerBound", lowerBound);
                anomaly.put("upperBound", upperBound);
                anomaly.put("anomalyType", value.compareTo(upperBound) > 0 ? "high" : "low");
                anomaly.put("method", "IQR");
                anomalies.add(anomaly);
            }
        }
        
        return anomalies;
    }

    /**
     * 综合异常检测
     * 同时使用Z-Score和IQR两种方法，返回两者都认为异常的点
     */
    public Map<String, Object> detectAnomaliesComprehensive(Long familyId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> zScoreAnomalies = detectAnomalies(familyId, startDate, endDate);
        List<Map<String, Object>> iqrAnomalies = detectAnomaliesWithIQR(familyId, startDate, endDate);
        
        // 找出两种方法都检测到的异常
        Set<String> zScoreDates = zScoreAnomalies.stream()
                .map(a -> String.valueOf(a.get("transaction_date")))
                .collect(java.util.stream.Collectors.toSet());
        
        List<Map<String, Object>> confirmedAnomalies = iqrAnomalies.stream()
                .filter(a -> zScoreDates.contains(String.valueOf(a.get("transaction_date"))))
                .toList();
        
        return Map.of(
            "zScoreAnomalies", zScoreAnomalies,
            "iqrAnomalies", iqrAnomalies,
            "confirmedAnomalies", confirmedAnomalies,
            "zScoreCount", zScoreAnomalies.size(),
            "iqrCount", iqrAnomalies.size(),
            "confirmedCount", confirmedAnomalies.size()
        );
    }

    // ==================== 季节性分析算法 ====================

    /**
     * 季节性分析
     * 识别消费的月度/季度/周度模式
     */
    public Map<String, Object> analyzeSeasonality(Long familyId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.size() < 30) {
            return Map.of("hasSeasonality", false, "message", "数据不足，需至少30天数据");
        }
        
        // 按星期分组分析
        Map<Integer, List<BigDecimal>> weekdayData = new HashMap<>();
        for (int i = 1; i <= 7; i++) weekdayData.put(i, new ArrayList<>());
        
        // 按月份分组分析
        Map<Integer, List<BigDecimal>> monthData = new HashMap<>();
        for (int i = 1; i <= 12; i++) monthData.put(i, new ArrayList<>());
        
        for (Map<String, Object> row : rawData) {
            LocalDate date = parseDate(row.get("transaction_date"));
            BigDecimal amount = parseAmount(row.get("amount"));
            if (date != null) {
                weekdayData.get(date.getDayOfWeek().getValue()).add(amount);
                monthData.get(date.getMonthValue()).add(amount);
            }
        }
        
        // 计算周度平均
        Map<String, BigDecimal> weekdayAvg = new LinkedHashMap<>();
        String[] weekdays = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        for (int i = 1; i <= 7; i++) {
            List<BigDecimal> values = weekdayData.get(i);
            if (!values.isEmpty()) {
                BigDecimal avg = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(new BigDecimal(values.size()), 2, RoundingMode.HALF_UP);
                weekdayAvg.put(weekdays[i - 1], avg);
            }
        }
        
        // 计算月度平均
        Map<String, BigDecimal> monthAvg = new LinkedHashMap<>();
        String[] months = {"一月", "二月", "三月", "四月", "五月", "六月", 
                          "七月", "八月", "九月", "十月", "十一月", "十二月"};
        for (int i = 1; i <= 12; i++) {
            List<BigDecimal> values = monthData.get(i);
            if (!values.isEmpty()) {
                BigDecimal avg = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(new BigDecimal(values.size()), 2, RoundingMode.HALF_UP);
                monthAvg.put(months[i - 1], avg);
            }
        }
        
        // 识别高消费周期
        String peakWeekday = findPeakPeriod(weekdayAvg);
        String peakMonth = findPeakPeriod(monthAvg);
        
        // 计算周末与工作日对比
        BigDecimal weekendAvg = BigDecimal.ZERO;
        BigDecimal weekdayAvgTotal = BigDecimal.ZERO;
        int weekendCount = 0, weekdayCount = 0;
        
        for (Map.Entry<String, BigDecimal> entry : weekdayAvg.entrySet()) {
            if (entry.getKey().equals("周六") || entry.getKey().equals("周日")) {
                weekendAvg = weekendAvg.add(entry.getValue());
                weekendCount++;
            } else {
                weekdayAvgTotal = weekdayAvgTotal.add(entry.getValue());
                weekdayCount++;
            }
        }
        
        if (weekendCount > 0) weekendAvg = weekendAvg.divide(new BigDecimal(weekendCount), 2, RoundingMode.HALF_UP);
        if (weekdayCount > 0) weekdayAvgTotal = weekdayAvgTotal.divide(new BigDecimal(weekdayCount), 2, RoundingMode.HALF_UP);
        
        BigDecimal weekendRatio = weekdayAvgTotal.compareTo(BigDecimal.ZERO) > 0 ?
                weekendAvg.divide(weekdayAvgTotal, 2, RoundingMode.HALF_UP) : BigDecimal.ONE;
        
        return Map.of(
            "hasSeasonality", true,
            "weekdayPattern", weekdayAvg,
            "monthPattern", monthAvg,
            "peakWeekday", peakWeekday,
            "peakMonth", peakMonth,
            "weekendAverage", weekendAvg,
            "weekdayAverage", weekdayAvgTotal,
            "weekendRatio", weekendRatio,
            "insight", generateSeasonalityInsight(peakWeekday, weekendRatio)
        );
    }

    private String findPeakPeriod(Map<String, BigDecimal> data) {
        return data.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("未知");
    }

    private String generateSeasonalityInsight(String peakWeekday, BigDecimal weekendRatio) {
        StringBuilder insight = new StringBuilder();
        insight.append(String.format("消费高峰在%s; ", peakWeekday));
        
        if (weekendRatio.compareTo(new BigDecimal("1.2")) > 0) {
            insight.append("周末消费明显高于工作日，建议关注周末支出");
        } else if (weekendRatio.compareTo(new BigDecimal("0.8")) < 0) {
            insight.append("工作日消费较高，可能与工作相关支出有关");
        } else {
            insight.append("周末与工作日消费较均衡");
        }
        
        return insight.toString();
    }

    // ==================== Holt-Winters指数平滑 ====================

    /**
     * Holt-Winters三次指数平滑预测
     * 支持趋势 + 季节性的时间序列预测
     * 
     * @param familyId 家庭ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param seasonLength 季节周期长度（7=周度, 30=月度）
     * @param predictDays 预测天数
     * @return 预测结果
     */
    public Map<String, Object> holtWintersPredict(Long familyId, LocalDate startDate, LocalDate endDate,
                                                   int seasonLength, int predictDays) {
        List<Map<String, Object>> rawData = transactionMapper.selectDailyExpenseHistory(familyId, startDate, endDate);
        
        if (rawData.size() < seasonLength * 2) {
            return Map.of(
                "success", false,
                "message", String.format("数据不足，Holt-Winters需要至少%d天数据", seasonLength * 2)
            );
        }
        
        // 提取数据序列
        List<BigDecimal> values = rawData.stream()
                .map(row -> parseAmount(row.get("amount")))
                .toList();
        
        int n = values.size();
        
        // 参数设置
        BigDecimal alpha = new BigDecimal("0.3");  // 水平平滑系数
        BigDecimal beta = new BigDecimal("0.1");   // 趋势平滑系数
        BigDecimal gamma = new BigDecimal("0.2");  // 季节平滑系数
        
        // 初始化
        BigDecimal[] level = new BigDecimal[n + predictDays];
        BigDecimal[] trend = new BigDecimal[n + predictDays];
        BigDecimal[] seasonal = new BigDecimal[n + predictDays + seasonLength];
        
        // 初始水平 = 第一个季节的平均值
        BigDecimal initSum = BigDecimal.ZERO;
        for (int i = 0; i < seasonLength && i < n; i++) {
            initSum = initSum.add(values.get(i));
        }
        level[0] = initSum.divide(new BigDecimal(Math.min(seasonLength, n)), 2, RoundingMode.HALF_UP);
        
        // 初始趋势
        if (n >= seasonLength * 2) {
            BigDecimal sum1 = BigDecimal.ZERO, sum2 = BigDecimal.ZERO;
            for (int i = 0; i < seasonLength; i++) {
                sum1 = sum1.add(values.get(i));
                sum2 = sum2.add(values.get(i + seasonLength));
            }
            trend[0] = sum2.subtract(sum1).divide(new BigDecimal(seasonLength * seasonLength), 4, RoundingMode.HALF_UP);
        } else {
            trend[0] = BigDecimal.ZERO;
        }
        
        // 初始化季节性因子
        for (int i = 0; i < seasonLength && i < n; i++) {
            seasonal[i] = level[0].compareTo(BigDecimal.ZERO) > 0 ?
                    values.get(i).divide(level[0], 4, RoundingMode.HALF_UP) : BigDecimal.ONE;
        }
        
        // 迭代计算
        for (int t = 1; t < n; t++) {
            BigDecimal value = values.get(t);
            int seasonIdx = (t - 1) % seasonLength;
            BigDecimal prevSeasonal = seasonal[seasonIdx].compareTo(BigDecimal.ZERO) > 0 ? 
                    seasonal[seasonIdx] : BigDecimal.ONE;
            
            // 更新水平
            level[t] = alpha.multiply(value.divide(prevSeasonal, 4, RoundingMode.HALF_UP))
                    .add(BigDecimal.ONE.subtract(alpha).multiply(level[t - 1].add(trend[t - 1])))
                    .setScale(2, RoundingMode.HALF_UP);
            
            // 更新趋势
            trend[t] = beta.multiply(level[t].subtract(level[t - 1]))
                    .add(BigDecimal.ONE.subtract(beta).multiply(trend[t - 1]))
                    .setScale(4, RoundingMode.HALF_UP);
            
            // 更新季节性
            BigDecimal newSeasonal = level[t].compareTo(BigDecimal.ZERO) > 0 ?
                    gamma.multiply(value.divide(level[t], 4, RoundingMode.HALF_UP))
                            .add(BigDecimal.ONE.subtract(gamma).multiply(prevSeasonal))
                            .setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ONE;
            seasonal[t % seasonLength + seasonLength] = newSeasonal; // 存储到下一轮
        }
        
        // 预测未来
        List<Map<String, Object>> predictions = new ArrayList<>();
        BigDecimal lastLevel = level[n - 1];
        BigDecimal lastTrend = trend[n - 1];
        
        LocalDate lastDate = parseDate(rawData.get(n - 1).get("transaction_date"));
        
        for (int h = 1; h <= predictDays; h++) {
            int seasonIdx = (n - 1 + h) % seasonLength;
            BigDecimal seasonFactor = seasonal[seasonIdx + seasonLength];
            if (seasonFactor == null || seasonFactor.compareTo(BigDecimal.ZERO) == 0) {
                seasonFactor = BigDecimal.ONE;
            }
            
            BigDecimal predicted = lastLevel.add(lastTrend.multiply(new BigDecimal(h)))
                    .multiply(seasonFactor)
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            
            LocalDate predictDate = lastDate != null ? lastDate.plusDays(h) : null;
            
            predictions.add(Map.of(
                "day", h,
                "date", predictDate != null ? predictDate.toString() : "Day " + h,
                "predicted", predicted,
                "seasonalFactor", seasonFactor
            ));
        }
        
        // 计算预测总和
        BigDecimal totalPredicted = predictions.stream()
                .map(p -> (BigDecimal) p.get("predicted"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        return Map.of(
            "success", true,
            "algorithm", "Holt-Winters",
            "parameters", Map.of("alpha", alpha, "beta", beta, "gamma", gamma),
            "seasonLength", seasonLength,
            "predictions", predictions,
            "totalPredicted", totalPredicted,
            "avgDailyPredicted", totalPredicted.divide(new BigDecimal(predictDays), 2, RoundingMode.HALF_UP),
            "lastLevel", lastLevel,
            "lastTrend", lastTrend
        );
    }

    // ==================== 分类预算预测 ====================

    /**
     * 按分类预测支出
     * 为每个消费分类单独进行预测
     */
    public Map<String, Object> predictByCategory(Long familyId, LocalDate startDate, LocalDate endDate, int predictDays) {
        // 获取按分类汇总的数据
        List<Map<String, Object>> categoryData = transactionMapper.sumByCategory(familyId, startDate, endDate);
        
        if (categoryData.isEmpty()) {
            return Map.of("success", false, "message", "无分类数据");
        }
        
        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        
        List<Map<String, Object>> categoryPredictions = new ArrayList<>();
        BigDecimal totalPredicted = BigDecimal.ZERO;
        
        for (Map<String, Object> category : categoryData) {
            Long categoryId = category.get("category_id") != null ? 
                    Long.valueOf(category.get("category_id").toString()) : null;
            String categoryName = category.get("category_name") != null ?
                    category.get("category_name").toString() : "未分类";
            BigDecimal total = parseAmount(category.get("total"));
            
            // 计算日均并预测
            BigDecimal dailyAvg = total.divide(new BigDecimal(totalDays), 2, RoundingMode.HALF_UP);
            BigDecimal predicted = dailyAvg.multiply(new BigDecimal(predictDays));
            
            categoryPredictions.add(Map.of(
                "categoryId", categoryId != null ? categoryId : 0,
                "categoryName", categoryName,
                "historicalTotal", total,
                "dailyAverage", dailyAvg,
                "predictedAmount", predicted.setScale(2, RoundingMode.HALF_UP),
                "percentage", BigDecimal.ZERO // 稍后计算
            ));
            
            totalPredicted = totalPredicted.add(predicted);
        }
        
        // 计算各分类占比
        for (Map<String, Object> pred : categoryPredictions) {
            BigDecimal amount = (BigDecimal) pred.get("predictedAmount");
            BigDecimal percentage = totalPredicted.compareTo(BigDecimal.ZERO) > 0 ?
                    amount.divide(totalPredicted, 4, RoundingMode.HALF_UP).multiply(new BigDecimal(100)) :
                    BigDecimal.ZERO;
            ((Map<String, Object>) pred).put("percentage", percentage.setScale(1, RoundingMode.HALF_UP));
        }
        
        // 按预测金额排序
        categoryPredictions.sort((a, b) -> 
                ((BigDecimal) b.get("predictedAmount")).compareTo((BigDecimal) a.get("predictedAmount")));
        
        return Map.of(
            "success", true,
            "predictDays", predictDays,
            "categoryPredictions", categoryPredictions,
            "totalPredicted", totalPredicted.setScale(2, RoundingMode.HALF_UP),
            "topCategory", categoryPredictions.isEmpty() ? null : categoryPredictions.get(0)
        );
    }

    /**
     * 高级预测报告
     * 综合多种算法的预测结果
     */
    public Map<String, Object> getAdvancedPredictionReport(Long familyId, LocalDate startDate, LocalDate endDate, int predictDays) {
        Map<String, Object> result = new HashMap<>();
        
        // 1. 基础统计
        result.put("basicStats", getComprehensivePrediction(familyId, startDate, endDate));
        
        // 2. 移动平均对比
        result.put("movingAverages", compareMovingAverages(familyId, endDate, 30));
        
        // 3. 季节性分析
        result.put("seasonality", analyzeSeasonality(familyId, startDate, endDate));
        
        // 4. Holt-Winters预测 (周度季节性)
        result.put("holtWinters", holtWintersPredict(familyId, startDate, endDate, 7, predictDays));
        
        // 5. 分类预测
        result.put("categoryPrediction", predictByCategory(familyId, startDate, endDate, predictDays));
        
        // 6. 异常检测
        result.put("anomalyDetection", detectAnomaliesComprehensive(familyId, startDate, endDate));
        
        // 7. 综合建议
        result.put("recommendations", generateRecommendations(result));
        
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<String> generateRecommendations(Map<String, Object> analysisData) {
        List<String> recommendations = new ArrayList<>();
        
        // 基于季节性分析
        Map<String, Object> seasonality = (Map<String, Object>) analysisData.get("seasonality");
        if (seasonality != null && Boolean.TRUE.equals(seasonality.get("hasSeasonality"))) {
            String peakWeekday = (String) seasonality.get("peakWeekday");
            recommendations.add(String.format("注意%s的支出控制，这是您的消费高峰期", peakWeekday));
            
            BigDecimal weekendRatio = (BigDecimal) seasonality.get("weekendRatio");
            if (weekendRatio != null && weekendRatio.compareTo(new BigDecimal("1.3")) > 0) {
                recommendations.add("周末消费较高，建议制定周末专项预算");
            }
        }
        
        // 基于异常检测
        Map<String, Object> anomaly = (Map<String, Object>) analysisData.get("anomalyDetection");
        if (anomaly != null) {
            Integer confirmedCount = (Integer) anomaly.get("confirmedCount");
            if (confirmedCount != null && confirmedCount > 0) {
                recommendations.add(String.format("检测到%d次异常消费，建议审视大额支出", confirmedCount));
            }
        }
        
        // 基于分类预测
        Map<String, Object> categoryPred = (Map<String, Object>) analysisData.get("categoryPrediction");
        if (categoryPred != null && Boolean.TRUE.equals(categoryPred.get("success"))) {
            Map<String, Object> topCategory = (Map<String, Object>) categoryPred.get("topCategory");
            if (topCategory != null) {
                String categoryName = (String) topCategory.get("categoryName");
                BigDecimal percentage = (BigDecimal) topCategory.get("percentage");
                if (percentage != null && percentage.compareTo(new BigDecimal(30)) > 0) {
                    recommendations.add(String.format("「%s」占支出%.1f%%，可考虑专项优化", 
                            categoryName, percentage.doubleValue()));
                }
            }
        }
        
        if (recommendations.isEmpty()) {
            recommendations.add("您的消费习惯较健康，继续保持！");
        }
        
        return recommendations;
    }
}
