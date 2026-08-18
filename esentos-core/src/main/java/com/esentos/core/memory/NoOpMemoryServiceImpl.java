package com.esentos.core.memory;

import com.esentos.core.runtime.Session;
import java.util.List;

/**
 * Fallback used until a real memory implementation is wired.
 *
 * @author ESentOS Team
 */
public final class NoOpMemoryServiceImpl implements MemoryService {

  public static final NoOpMemoryServiceImpl INSTANCE = new NoOpMemoryServiceImpl();

  private NoOpMemoryServiceImpl() {}

  @Override
  public String buildContext(Session session) {
    return "Long-term memory is not enabled yet.";
  }

  @Override
  public void remember(String content, MemoryScope scope) {
    // No-op fallback keeps existing runtime behavior.
  }

  @Override
  public List<String> recall(String keyword) {
    return List.of();
  }
}
