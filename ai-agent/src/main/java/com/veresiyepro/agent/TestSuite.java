package com.veresiyepro.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Projedeki mevcut testler. Testler çalıştırılmaz, kaynak dosyalarındaki adları okunur.
 *
 * @param sources bütün test kaynakları; bir hata kodunun beklenip beklenmediğine buradan bakılır
 */
public record TestSuite(List<TestCase> tests, String sources) {

    public enum Level { UNIT, INTEGRATION, E2E }

    /** @param requirements test adındaki gereksinim kodları, ör. [FR-04][FR-05] */
    public record TestCase(Level level, String className, String name, Set<String> requirements) {
    }

    /** Test adı: {@code @DisplayName("...")} veya {@code @ParameterizedTest(name = "...")}. */
    private static final Pattern NAME = Pattern.compile(
            "@(?:DisplayName|ParameterizedTest)\\s*\\(\\s*(?:name\\s*=\\s*)?\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern CODE = Pattern.compile("\\[(FR-\\d+)]");

    public static TestSuite read(Path testRoot) throws IOException {
        List<Path> files;
        try (Stream<Path> paths = Files.walk(testRoot)) {
            files = paths.filter(p -> levelOf(p) != null).sorted().toList();
        }
        List<TestCase> tests = new ArrayList<>();
        StringBuilder sources = new StringBuilder();
        for (Path file : files) {
            String source = Files.readString(file);
            sources.append(source).append('\n');
            String className = file.getFileName().toString().replace(".java", "");
            NAME.matcher(source).results().forEach(match -> {
                String name = match.group(1).replace("\\\"", "\"");
                Set<String> codes = CODE.matcher(name).results().map(c -> c.group(1))
                        .collect(Collectors.toCollection(TreeSet::new));
                if (!codes.isEmpty()) {
                    tests.add(new TestCase(levelOf(file), className, name, codes));
                }
            });
        }
        return new TestSuite(tests, sources.toString());
    }

    public long count(String requirementId, Level level) {
        return tests.stream().filter(t -> t.level() == level && t.requirements().contains(requirementId)).count();
    }

    public boolean mentions(String errorCode) {
        return Pattern.compile("\\b" + Pattern.quote(errorCode) + "\\b").matcher(sources).find();
    }

    private static Level levelOf(Path file) {
        String name = file.getFileName().toString();
        if (name.endsWith("Test.java") && !name.equals("BrowserTest.java")) {
            return Level.UNIT;
        }
        if (name.endsWith("IT.java")) {
            return Level.INTEGRATION;
        }
        return name.endsWith("E2E.java") ? Level.E2E : null;
    }
}
