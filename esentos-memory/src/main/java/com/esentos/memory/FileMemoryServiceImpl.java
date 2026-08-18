package com.esentos.memory;

import com.esentos.core.memory.MemoryScope;
import com.esentos.core.memory.MemoryService;
import com.esentos.core.runtime.Session;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Memory facade backed by the local long-term memory file.
 *
 * @author ESentOS Team
 */
public class FileMemoryServiceImpl implements MemoryService {

  private final LongTermMemory longTermMemory;

  public FileMemoryServiceImpl(Path memoryFile) {
    this(new LongTermMemory(memoryFile));
  }

  public FileMemoryServiceImpl(LongTermMemory longTermMemory) {
    this.longTermMemory = Objects.requireNonNull(longTermMemory, "longTermMemory");
  }

  @Override
  public String buildContext(Session session) {
    String longTermContext = longTermMemory.load();
    String sessionContext = sessionContext(session);
    if (longTermContext.isBlank()) {
      return sessionContext;
    }
    if (sessionContext.isBlank()) {
      return longTermContext;
    }
    return longTermContext + System.lineSeparator() + System.lineSeparator() + sessionContext;
  }

  @Override
  public void remember(String content, MemoryScope scope) {
    longTermMemory.append(content, scope == null ? MemoryScope.ARCHIVAL : scope);
  }

  @Override
  public List<String> recall(String keyword) {
    return longTermMemory.recallByKeyword(keyword);
  }

  private static String sessionContext(Session session) {
    if (session == null || session.turns().isEmpty()) {
      return "";
    }
    String turns =
        session.turns().stream()
            .map(turn -> "- " + turn.role() + ": " + turn.content())
            .collect(Collectors.joining(System.lineSeparator()));
    return "## 会话记忆" + System.lineSeparator() + turns;
  }
}
