package com.esentos.memory;

import com.esentos.core.memory.MemoryScope;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * File-backed long-term memory split into core and archival sections.
 *
 * @author ESentOS Team
 */
public class LongTermMemory {

  static final String CORE_HEADER = "## 核心记忆";
  static final String ARCHIVE_HEADER = "## 归档记忆";
  static final int DEFAULT_MAX_ARCHIVE_CHARS = 4000;

  private final Path memoryFile;
  private final int maxArchiveChars;

  public LongTermMemory(Path memoryFile) {
    this(memoryFile, DEFAULT_MAX_ARCHIVE_CHARS);
  }

  LongTermMemory(Path memoryFile, int maxArchiveChars) {
    this.memoryFile = Objects.requireNonNull(memoryFile, "memoryFile");
    this.maxArchiveChars = maxArchiveChars;
  }

  public synchronized void append(String content, MemoryScope scope) {
    if (content == null || content.isBlank()) {
      throw new IllegalArgumentException("content must not be blank");
    }
    MemoryDocument document = readDocument();
    String entry = "- [" + LocalDate.now() + "] " + content.strip();
    if (scope == MemoryScope.CORE) {
      document = new MemoryDocument(appendLine(document.core(), entry), document.archive());
    } else {
      document = new MemoryDocument(document.core(), appendLine(document.archive(), entry));
    }
    writeDocument(document);
  }

  public synchronized String load() {
    MemoryDocument document = readDocument();
    String core = document.core().strip();
    String archive = truncateIfNeeded(document.archive().strip());
    if (core.isBlank() && archive.isBlank()) {
      return "";
    }
    StringBuilder builder = new StringBuilder();
    if (!core.isBlank()) {
      builder.append(CORE_HEADER).append(System.lineSeparator()).append(core);
    }
    if (!archive.isBlank()) {
      if (!builder.isEmpty()) {
        builder.append(System.lineSeparator()).append(System.lineSeparator());
      }
      builder.append(ARCHIVE_HEADER).append(System.lineSeparator()).append(archive);
    }
    return builder.toString();
  }

  public synchronized List<String> recallByKeyword(String keyword) {
    if (keyword == null || keyword.isBlank()) {
      return List.of();
    }
    String archive = readDocument().archive();
    return archive.lines().filter(line -> line.contains(keyword)).toList();
  }

  private MemoryDocument readDocument() {
    try {
      ensureFile();
      return parse(Files.readString(memoryFile));
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read memory file: " + memoryFile, e);
    }
  }

  private void writeDocument(MemoryDocument document) {
    try {
      ensureFile();
      Files.writeString(memoryFile, render(document));
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to write memory file: " + memoryFile, e);
    }
  }

  private void ensureFile() throws IOException {
    Path parent = memoryFile.getParent();
    if (parent != null) {
      Files.createDirectories(parent);
    }
    if (Files.notExists(memoryFile)) {
      Files.writeString(memoryFile, render(new MemoryDocument("", "")));
    }
  }

  private MemoryDocument parse(String raw) {
    String normalized = normalize(raw);
    String core = section(normalized, CORE_HEADER);
    String archive = section(normalized, ARCHIVE_HEADER);
    return new MemoryDocument(core, archive);
  }

  private static String section(String raw, String header) {
    int headerIndex = raw.indexOf(header);
    if (headerIndex < 0) {
      return "";
    }
    int start = raw.indexOf('\n', headerIndex);
    if (start < 0) {
      return "";
    }
    int next = raw.indexOf("\n## ", start + 1);
    int end = next < 0 ? raw.length() : next;
    return raw.substring(start + 1, end).strip();
  }

  private String render(MemoryDocument document) {
    String archive = truncateIfNeeded(document.archive().strip());
    return CORE_HEADER
        + System.lineSeparator()
        + document.core().strip()
        + System.lineSeparator()
        + System.lineSeparator()
        + ARCHIVE_HEADER
        + System.lineSeparator()
        + archive
        + System.lineSeparator();
  }

  private String truncateIfNeeded(String archive) {
    if (archive.length() <= maxArchiveChars) {
      return archive;
    }
    return archive.substring(archive.length() - maxArchiveChars);
  }

  private static String appendLine(String existing, String entry) {
    if (existing == null || existing.isBlank()) {
      return entry;
    }
    return existing.stripTrailing() + System.lineSeparator() + entry;
  }

  private static String normalize(String value) {
    return value.replace("\r\n", "\n").replace('\r', '\n');
  }

  private record MemoryDocument(String core, String archive) {}
}
