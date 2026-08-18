package com.esentos.core.memory;

import java.util.Locale;

/**
 * Retention scope for long-term Agent memory.
 *
 * @author ESentOS Team
 */
public enum MemoryScope {
  /** Always injected and never trimmed. */
  CORE,

  /** Retained as searchable archive and eligible for archive-only trimming. */
  ARCHIVAL;

  /**
   * Parses external scope input and defaults blank values to archival memory.
   *
   * @param value scope text
   * @return parsed memory scope
   */
  public static MemoryScope from(String value) {
    if (value == null || value.isBlank()) {
      return ARCHIVAL;
    }
    return MemoryScope.valueOf(value.trim().toUpperCase(Locale.ROOT));
  }
}
