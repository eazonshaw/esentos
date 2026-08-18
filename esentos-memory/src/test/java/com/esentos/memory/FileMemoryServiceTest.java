package com.esentos.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.esentos.core.memory.MemoryScope;
import com.esentos.core.runtime.Session;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileMemoryServiceTest {

  @TempDir private Path tempDir;

  @Test
  @DisplayName("写入后下一次 buildContext 立即可见")
  void buildContext_readsImmediatelyAfterRemember() {
    FileMemoryServiceImpl service = service();

    service.remember("刚记的事", MemoryScope.ARCHIVAL);

    assertTrue(service.buildContext(new Session("s-1", "ops-agent")).contains("刚记的事"));
  }

  @Test
  @DisplayName("上下文同时包含长期记忆和会话记忆")
  void buildContext_combinesLongTermMemoryAndSessionTurns() {
    FileMemoryServiceImpl service = service();
    service.remember("用户喜欢 Java", MemoryScope.CORE);
    Session session = new Session("s-1", "ops-agent");
    session.appendUserMessage("今天聊内存模块");

    String context = service.buildContext(session);

    assertTrue(context.contains("用户喜欢 Java"));
    assertTrue(context.contains("- user: 今天聊内存模块"));
  }

  @Test
  @DisplayName("重建服务实例后仍能读取长期记忆")
  void buildContext_readsPersistedMemoryFromNewServiceInstance() {
    Path file = tempDir.resolve("MEMORY.md");
    new FileMemoryServiceImpl(file).remember("跨重启保留", MemoryScope.ARCHIVAL);

    FileMemoryServiceImpl restarted = new FileMemoryServiceImpl(file);

    assertTrue(restarted.buildContext(new Session("s-1", "ops-agent")).contains("跨重启保留"));
  }

  @Test
  @DisplayName("空记忆和空会话返回空上下文")
  void buildContext_returnsEmptyContextWhenNoMemoryExists() {
    assertEquals("", service().buildContext(new Session("s-1", "ops-agent")));
  }

  private FileMemoryServiceImpl service() {
    return new FileMemoryServiceImpl(tempDir.resolve("MEMORY.md"));
  }
}
