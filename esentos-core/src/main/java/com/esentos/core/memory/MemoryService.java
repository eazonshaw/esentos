package com.esentos.core.memory;

import com.esentos.core.runtime.Session;
import java.util.List;

/**
 * Runtime-facing facade for session and long-term Agent memory.
 *
 * @author ESentOS Team
 */
public interface MemoryService {

  /**
   * Builds memory context for one runtime turn.
   *
   * @param session current session
   * @return context text to inject into the prompt
   */
  String buildContext(Session session);

  /**
   * Records one memory item.
   *
   * @param content memory content
   * @param scope retention scope
   */
  void remember(String content, MemoryScope scope);

  /**
   * Recalls long-term memory by keyword.
   *
   * @param keyword recall keyword
   * @return matching memory entries
   */
  List<String> recall(String keyword);
}
