package com.veresiyepro.agent;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

/** Uygulamanın log dosyası. Bir senaryo sırasında eklenen satırları okur; dosya verilmediyse hep boş döner. */
public final class AppLog {

    private static final int MAX_LENGTH = 2500;

    private final Path file;

    /** @param file null olabilir */
    public AppLog(Path file) {
        if (file != null && !Files.isReadable(file)) {
            throw new IllegalArgumentException("Log dosyası okunamıyor: " + file);
        }
        this.file = file;
    }

    public long position() throws IOException {
        return file == null ? 0 : Files.size(file);
    }

    /** @return verilen konumdan sonra yazılanların son bölümü; hata izinden yalnızca uygulamanın kendi satırları */
    public String since(long position) throws IOException {
        if (file == null) {
            return "";
        }
        byte[] bytes;
        try (RandomAccessFile log = new RandomAccessFile(file.toFile(), "r")) {
            log.seek(position);
            bytes = new byte[(int) Math.max(0, log.length() - position)];
            log.readFully(bytes);
        }
        String text = new String(bytes, StandardCharsets.UTF_8).lines()
                .filter(line -> !line.startsWith("\tat ") || line.contains("com.veresiyepro"))
                .collect(Collectors.joining("\n"));
        return text.length() > MAX_LENGTH ? "…" + text.substring(text.length() - MAX_LENGTH) : text;
    }
}
