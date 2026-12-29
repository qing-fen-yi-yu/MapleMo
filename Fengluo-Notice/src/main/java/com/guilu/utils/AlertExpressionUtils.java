package com.guilu.utils;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 告警条件表达式解析。
 * <p>
 * 支持 {@code >= 80}、{@code value > 80}、{@code between 10, 20} 等简单数值比较。
 */
public final class AlertExpressionUtils {

    public record EvaluationResult(boolean matched, double threshold) {
    }

    private static final Pattern COMPARE_PATTERN = Pattern.compile(
            "^\\s*(?:value\\s*)?(>=|<=|==|!=|>|<|=|gte|gt|lte|lt|eq|ne)\\s*(-?\\d+(?:\\.\\d+)?)\\s*$",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern BETWEEN_PATTERN = Pattern.compile(
            "^\\s*(?:value\\s+)?between\\s*(-?\\d+(?:\\.\\d+)?)\\s*(?:and|,)\\s*(-?\\d+(?:\\.\\d+)?)\\s*$",
            Pattern.CASE_INSENSITIVE);

    private AlertExpressionUtils() {
    }

    public static Optional<EvaluationResult> evaluate(String expression, double value) {
        if (StringUtils.isBlank(expression)) {
            return Optional.empty();
        }
        String normalized = expression.trim();
        Matcher between = BETWEEN_PATTERN.matcher(normalized);
        if (between.matches()) {
            double min = Double.parseDouble(between.group(1));
            double max = Double.parseDouble(between.group(2));
            return Optional.of(new EvaluationResult(value >= min && value <= max, max));
        }
        Matcher matcher = COMPARE_PATTERN.matcher(normalized);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String operator = matcher.group(1).toLowerCase(Locale.ROOT);
        double threshold = Double.parseDouble(matcher.group(2));
        boolean matched = switch (operator) {
            case ">", "gt" -> value > threshold;
            case ">=", "gte" -> value >= threshold;
            case "<", "lt" -> value < threshold;
            case "<=", "lte" -> value <= threshold;
            case "==", "=", "eq" -> Double.compare(value, threshold) == 0;
            case "!=", "ne" -> Double.compare(value, threshold) != 0;
            default -> false;
        };
        return Optional.of(new EvaluationResult(matched, threshold));
    }
}
