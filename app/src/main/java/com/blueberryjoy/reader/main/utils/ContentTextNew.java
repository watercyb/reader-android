package com.blueberryjoy.reader.main.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.blueberryjoy.reader.settings.ReaderSettings;

/**
 * Repeat compression without backtracking regular expressions.
 * Delimiter-separated repeats run first so spaces are not absorbed into an
 * adjacent-repeat unit before the full separated run can be recognized.
 */
public final class ContentTextNew {
    private ContentTextNew() {
    }

    @NonNull
    public static String compressRepeatsRegex(@Nullable String text) {
        int threshold = ReaderSettings.getReduceRepeatText();
        if (text == null || text.isEmpty() || threshold <= 1) {
            return stripIfOnlyPunctuation(text);
        }

        String compressed = replaceSeparatedSequences(text, threshold);
        compressed = replaceAdjacentSequences(compressed, threshold);
        return stripIfOnlyPunctuation(compressed);
    }

    @NonNull
    private static String replaceAdjacentSequences(@NonNull String text, int threshold) {
        StringBuilder result = new StringBuilder(text.length());
        int cursor = 0;

        while (cursor < text.length()) {
            Repeat repeat = findAdjacentRepeat(text, cursor, threshold);
            if (repeat == null) {
                int next = nextCodePointIndex(text, cursor);
                result.append(text, cursor, next);
                cursor = next;
                continue;
            }

            if (isShortAsciiNumber(text, cursor, repeat.end)) {
                result.append(text, cursor, repeat.end);
            } else {
                result.append(text, cursor, repeat.unitEnd);
            }
            cursor = repeat.end;
        }

        return result.toString();
    }

    @Nullable
    private static Repeat findAdjacentRepeat(@NonNull String text, int start, int threshold) {
        // The old lazy capture selected the shortest unit that repeats.
        for (int unitEnd = nextCodePointIndex(text, start); unitEnd <= text.length();
             unitEnd = unitEnd == text.length() ? text.length() + 1 : nextCodePointIndex(text, unitEnd)) {
            int unitLength = unitEnd - start;
            if ((long) unitLength * threshold > text.length() - start) break;
            int end = unitEnd;
            int count = 1;
            while (end + unitLength <= text.length()
                    && text.regionMatches(start, text, end, unitLength)) {
                end += unitLength;
                count++;
            }
            if (count >= threshold) return new Repeat(unitEnd, end, unitEnd);
        }
        return null;
    }

    @NonNull
    private static String replaceSeparatedSequences(@NonNull String text, int threshold) {
        StringBuilder result = new StringBuilder(text.length());
        int cursor = 0;

        while (cursor < text.length()) {
            Repeat repeat = findSeparatedRepeat(text, cursor, threshold);
            if (repeat == null) {
                int next = nextCodePointIndex(text, cursor);
                result.append(text, cursor, next);
                cursor = next;
                continue;
            }

            result.append(text, cursor, repeat.unitEnd);
            // Keep one original separator after a compressed separated run.
            result.append(text, repeat.unitEnd, repeat.separatorEnd);
            cursor = repeat.end;
        }

        return result.toString();
    }

    @Nullable
    private static Repeat findSeparatedRepeat(@NonNull String text, int start, int threshold) {
        int firstUnitEnd = nextCodePointIndex(text, start);
        if (firstUnitEnd >= text.length()) return null;

        // Prefer the first delimiter-bounded unit. This keeps repeated words
        // from being grouped into a longer phrase that also happens to repeat.
        int firstDelimiterStart = start;
        while (firstDelimiterStart < text.length()) {
            int codePoint = text.codePointAt(firstDelimiterStart);
            if (codePoint == ',' || codePoint == '\uFF0C' || codePoint == '\u3001'
                    || Character.isWhitespace(codePoint)) break;
            firstDelimiterStart += Character.charCount(codePoint);
        }
        if (firstDelimiterStart < text.length() && firstDelimiterStart > start) {
            Repeat wordRepeat = findSeparatedRepeatForUnit(text, start, firstDelimiterStart, threshold);
            if (wordRepeat != null) return wordRepeat;
        }

        // The separated expression requires a unit of at least two code points.
        for (int unitEnd = nextCodePointIndex(text, firstUnitEnd); unitEnd <= text.length();
             unitEnd = unitEnd == text.length() ? text.length() + 1 : nextCodePointIndex(text, unitEnd)) {
            if (unitEnd == firstDelimiterStart) continue;
            Repeat repeat = findSeparatedRepeatForUnit(text, start, unitEnd, threshold);
            if (repeat != null) return repeat;
        }
        return null;
    }

    @Nullable
    private static Repeat findSeparatedRepeatForUnit(@NonNull String text, int start, int unitEnd,
                                                     int threshold) {
        if (unitEnd - start < 2) return null;
        int unitLength = unitEnd - start;
        int end = unitEnd;
        int firstSeparatorEnd = -1;
        int count = 1;

        while (count < threshold) {
            int delimiterEnd = consumeDelimiters(text, end);
            if (delimiterEnd == end || delimiterEnd + unitLength > text.length()
                    || !text.regionMatches(start, text, delimiterEnd, unitLength)) break;
            if (firstSeparatorEnd < 0) firstSeparatorEnd = delimiterEnd;
            end = delimiterEnd + unitLength;
            count++;
        }
        if (count < threshold) return null;

        while (true) {
            int delimiterEnd = consumeDelimiters(text, end);
            if (delimiterEnd == end || delimiterEnd + unitLength > text.length()
                    || !text.regionMatches(start, text, delimiterEnd, unitLength)) break;
            end = delimiterEnd + unitLength;
        }
        return new Repeat(unitEnd, end, firstSeparatorEnd);
    }

    private static int consumeDelimiters(@NonNull String text, int start) {
        int cursor = start;
        while (cursor < text.length()) {
            int codePoint = text.codePointAt(cursor);
            if (codePoint != ',' && codePoint != '\uFF0C' && codePoint != '\u3001'
                    && !Character.isWhitespace(codePoint)) break;
            cursor += Character.charCount(codePoint);
        }
        return cursor;
    }

    private static boolean isShortAsciiNumber(@NonNull String text, int start, int end) {
        int length = end - start;
        if (length < 1 || length > 10) return false;
        for (int i = start; i < end; i++) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') return false;
        }
        return true;
    }

    private static int nextCodePointIndex(@NonNull String text, int index) {
        return index + Character.charCount(text.codePointAt(index));
    }

    @NonNull
    private static String stripIfOnlyPunctuation(@Nullable String text) {
        if (text == null || text.isEmpty()) return "";
        boolean allPunctuation = text.codePoints().allMatch(codePoint -> {
            int type = Character.getType(codePoint);
            return type == Character.CONNECTOR_PUNCTUATION
                    || type == Character.DASH_PUNCTUATION
                    || type == Character.START_PUNCTUATION
                    || type == Character.END_PUNCTUATION
                    || type == Character.OTHER_PUNCTUATION
                    || type == Character.INITIAL_QUOTE_PUNCTUATION
                    || type == Character.FINAL_QUOTE_PUNCTUATION;
        });
        return allPunctuation ? "" : text;
    }

    private record Repeat(int unitEnd, int end, int separatorEnd) {
    }
}
