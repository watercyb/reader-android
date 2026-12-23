package com.blueberryjoy.reader.main.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.blueberryjoy.reader.settings.ReaderSettings;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ContentText {

    @NonNull
    public static String compressRepeatsRegex(@Nullable String s) {
        int threshold = ReaderSettings.getReduceRepeatText();
        if (s == null || s.length() < threshold)
            return stripIfOnlyPunctuation(s);

        // 1. Compress repeated adjacent sequences.
        s = replaceAdjacentSequences(s, threshold, Pattern.compile(String.format("(.{1,}?)(?:\\1){%s,}", threshold - 1), Pattern.DOTALL));

        // 2. Compress repeated sequences separated by delimiters.
        s = replaceSeparatedSequences(s, threshold, Pattern.compile(String.format("(.{2,}?)(?:[,，、\\s]+\\1){%s,}", threshold - 1), Pattern.DOTALL));

        s = stripIfOnlyPunctuation(s);

        return s;
    }

    @NonNull
    private static String replaceSeparatedSequences(@NonNull String s, int threshold, @NonNull Pattern pattern) {
        Matcher matcher = pattern.matcher(s);
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;

        while (matcher.find()) {
            String unit = matcher.group(1);
            if (unit == null || unit.isEmpty()) {
                continue;
            }

            String matched = matcher.group();

            // Count non-overlapping occurrences of the repeated unit.
            int count = 0;
            int pos = 0;

            while ((pos = matched.indexOf(unit, pos)) != -1) {
                count++;
                pos += unit.length();
            }

            if (count < threshold) {
                continue;
            }

            result.append(s, lastEnd, matcher.start());
            result.append(unit);
            lastEnd = matcher.end();
        }

        result.append(s, lastEnd, s.length());
        return result.toString();
    }

    @NonNull
    private static String replaceAdjacentSequences(@NonNull String s, int threshold, @NonNull Pattern pattern) {
        Matcher matcher = pattern.matcher(s);
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;

        while (matcher.find()) {
            String unit = matcher.group(1);
            if (unit == null || unit.isEmpty()) {
                continue;
            }

            String matched = matcher.group();

            if (matched.matches("\\d{1,10}")) {
                continue;
            }

            int unitLength = unit.codePointCount(0, unit.length());
            int matchedLength =
                    matched.codePointCount(0, matched.length());

            if (unitLength == 0
                    || matchedLength % unitLength != 0) {
                continue;
            }

            int count = matchedLength / unitLength;

            if (count < threshold) {
                continue;
            }

            result.append(s, lastEnd, matcher.start());
            result.append(unit);
            lastEnd = matcher.end();
        }

        result.append(s, lastEnd, s.length());
        return result.toString();
    }

    @NonNull
    private static String stripIfOnlyPunctuation(String str) {
        if (str == null || str.isEmpty())
            return "";
        boolean allPunctuation = str.codePoints().allMatch(codePoint -> {
            int type = Character.getType(codePoint);
            return type == Character.CONNECTOR_PUNCTUATION
                    || type == Character.DASH_PUNCTUATION
                    || type == Character.START_PUNCTUATION
                    || type == Character.END_PUNCTUATION
                    || type == Character.OTHER_PUNCTUATION
                    || type == Character.INITIAL_QUOTE_PUNCTUATION
                    || type == Character.FINAL_QUOTE_PUNCTUATION;
        });
        return allPunctuation ? "" : str;
    }
}
