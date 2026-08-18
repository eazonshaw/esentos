package com.esentos.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.memory.MemoryScope;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LongTermMemoryTest {

  @TempDir private Path tempDir;

  @Test
  @DisplayName("scope 路由到正确记忆分区")
  void append_routesScopeToExpectedSection() throws IOException {
    Path file = tempDir.resolve("MEMORY.md");
    LongTermMemory memory = new LongTermMemory(file);

    memory.append("核心事实", MemoryScope.CORE);
    memory.append("归档事实", MemoryScope.ARCHIVAL);

    String raw = Files.readString(file);
    assertTrue(raw.indexOf("核心事实") < raw.indexOf(LongTermMemory.ARCHIVE_HEADER));
    assertTrue(raw.indexOf("归档事实") > raw.indexOf(LongTermMemory.ARCHIVE_HEADER));
  }

  @Test
  @DisplayName("截断只裁归档区，核心记忆一字不丢")
  void load_truncatesOnlyArchiveAndKeepsCoreMemory() {
    LongTermMemory memory = new LongTermMemory(tempDir.resolve("MEMORY.md"), 120);
    memory.append("用户叫小王，偏好 Java", MemoryScope.CORE);
    for (int index = 0; index < 50; index++) {
      memory.append("归档流水 " + index, MemoryScope.ARCHIVAL);
    }

    String loaded = memory.load();

    assertTrue(loaded.contains("用户叫小王，偏好 Java"));
    assertFalse(loaded.contains("归档流水 0"));
    assertTrue(loaded.contains("归档流水 49"));
  }

  @Test
  @DisplayName("recallByKeyword 只检索归档记忆")
  void recallByKeyword_searchesArchiveOnly() {
    LongTermMemory memory = new LongTermMemory(tempDir.resolve("MEMORY.md"));
    memory.append("Java 核心事实", MemoryScope.CORE);
    memory.append("Java 归档事实", MemoryScope.ARCHIVAL);

    List<String> hits = memory.recallByKeyword("Java");

    assertEquals(1, hits.size());
    assertTrue(hits.get(0).contains("Java 归档事实"));
  }

  @Test
  @DisplayName("重复写入不破坏双分区结构")
  void append_preservesSectionStructureAfterRepeatedWrites() throws IOException {
    Path file = tempDir.resolve("MEMORY.md");
    LongTermMemory memory = new LongTermMemory(file);
    for (int index = 0; index < 10; index++) {
      memory.append("归档 " + index, MemoryScope.ARCHIVAL);
    }

    String raw = Files.readString(file);

    assertEquals(1, count(raw, LongTermMemory.CORE_HEADER));
    assertEquals(1, count(raw, LongTermMemory.ARCHIVE_HEADER));
  }

  private static int count(String value, String pattern) {
    int count = 0;
    int from = 0;
    while (from >= 0) {
      from = value.indexOf(pattern, from);
      if (from >= 0) {
        count++;
        from += pattern.length();
      }
    }
    return count;
  }
}
