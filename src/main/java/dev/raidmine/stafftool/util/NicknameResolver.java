package dev.raidmine.stafftool.util;

import net.minecraft.text.Style;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NicknameResolver {
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_]{2,16}$");
    private static final Pattern COMMAND_NAME = Pattern.compile(
            "(?:^|\\s)/(?:msg|tell|w|whisper|m|reply|r|party\\s+invite|friend\\s+add)\\s+([A-Za-z0-9_]{2,16})(?:\\s|$)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern RECORD_VALUE = Pattern.compile("(?:value|command|suggestion)=([^,)}]+)", Pattern.CASE_INSENSITIVE);

    private NicknameResolver() {
    }

    public static Optional<String> fromStyle(Style style) {
        if (style == null) {
            return Optional.empty();
        }

        Set<String> candidates = new LinkedHashSet<>();
        addCandidate(candidates, style.getInsertion());
        inspectObject(style.getClickEvent(), candidates);
        inspectObject(style.getHoverEvent(), candidates);

        return candidates.stream()
                .map(NicknameResolver::clean)
                .filter(NicknameResolver::isValid)
                .filter(value -> !isUiWord(value))
                .findFirst();
    }


    public static Optional<String> fromClickedLine(String line, int charStart, int charEnd) {
        if (line == null || line.isEmpty() || charStart < 0 || charStart >= line.length()) {
            return Optional.empty();
        }
        int start = Math.max(0, charStart);
        int end = Math.min(line.length(), Math.max(charEnd, start + 1));
        while (start > 0 && isNicknameChar(line.charAt(start - 1))) {
            start--;
        }
        while (end < line.length() && isNicknameChar(line.charAt(end))) {
            end++;
        }
        String candidate = line.substring(start, end);
        if (!isValid(candidate) || isUiWord(candidate)) {
            return Optional.empty();
        }

        int separator = firstSeparator(line);
        boolean enclosed = start > 0 && end < line.length()
                && ((line.charAt(start - 1) == '<' && line.charAt(end) == '>')
                || (line.charAt(start - 1) == '(' && line.charAt(end) == ')'));
        boolean inChatPrefix = separator >= 0 ? start <= separator : start <= Math.min(36, line.length());
        return enclosed || inChatPrefix ? Optional.of(candidate) : Optional.empty();
    }

    private static int firstSeparator(String line) {
        int best = -1;
        for (char separator : new char[]{':', '»', '›'}) {
            int index = line.indexOf(separator);
            if (index >= 0 && (best < 0 || index < best)) {
                best = index;
            }
        }
        return best;
    }

    private static boolean isNicknameChar(char character) {
        return character == '_'
                || character >= 'A' && character <= 'Z'
                || character >= 'a' && character <= 'z'
                || character >= '0' && character <= '9';
    }

    public static boolean isValid(String value) {
        return value != null && VALID.matcher(value).matches();
    }

    private static void inspectObject(Object object, Set<String> candidates) {
        if (object == null) {
            return;
        }

        for (String methodName : new String[]{"value", "getValue", "command", "suggestion"}) {
            try {
                Method method = object.getClass().getMethod(methodName);
                Object value = method.invoke(object);
                if (value != null) {
                    addFromString(candidates, value.toString());
                }
            } catch (ReflectiveOperationException ignored) {
                // Different Minecraft mappings expose different record/accessor names.
            }
        }
        addFromString(candidates, object.toString());
    }

    private static void addFromString(Set<String> candidates, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        addCandidate(candidates, value);

        Matcher commandMatcher = COMMAND_NAME.matcher(value);
        while (commandMatcher.find()) {
            addCandidate(candidates, commandMatcher.group(1));
        }

        Matcher recordMatcher = RECORD_VALUE.matcher(value);
        while (recordMatcher.find()) {
            addCandidate(candidates, recordMatcher.group(1));
        }
    }

    private static void addCandidate(Set<String> candidates, String value) {
        if (value != null && !value.isBlank()) {
            candidates.add(value);
        }
    }

    private static String clean(String value) {
        String result = value == null ? "" : value.trim();
        result = result.replace("\\\"", "").replace("\"", "");
        if (result.startsWith("/")) {
            Matcher matcher = COMMAND_NAME.matcher(result);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        int space = result.indexOf(' ');
        if (space > 0) {
            result = result.substring(0, space);
        }
        return result.replaceAll("[^A-Za-z0-9_]", "");
    }

    private static boolean isUiWord(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return normalized.equals("raidmine") || normalized.equals("global") || normalized.equals("local");
    }
}
