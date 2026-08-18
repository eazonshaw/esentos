package com.esentos.core.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MemoryScopeTest {

  @Test
  @DisplayName("scope 为空时默认写入归档记忆")
  void from_defaultsBlankScopeToArchival() {
    assertEquals(MemoryScope.ARCHIVAL, MemoryScope.from(null));
    assertEquals(MemoryScope.ARCHIVAL, MemoryScope.from(" "));
  }

  @Test
  @DisplayName("scope 参数大小写不敏感")
  void from_acceptsCaseInsensitiveScope() {
    assertEquals(MemoryScope.CORE, MemoryScope.from("core"));
    assertEquals(MemoryScope.ARCHIVAL, MemoryScope.from("ARCHIVAL"));
  }

  @Test
  @DisplayName("未知 scope 明确失败")
  void from_rejectsUnknownScope() {
    assertThrows(IllegalArgumentException.class, () -> MemoryScope.from("semantic"));
  }
}
