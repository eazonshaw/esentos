package com.esentos.storage.llm;

import java.util.List;

/**
 * Repository for LLM call audit rows.
 *
 * @author ESentOS Team
 */
public interface LlmCallRepository extends LlmCallRecorder {

  /**
   * Saves one LLM call audit row.
   *
   * @param llmCall call audit row
   * @return saved row including generated id when available
   */
  LlmCall save(LlmCall llmCall);

  /**
   * Finds LLM call rows for one session.
   *
   * @param sessionId session id
   * @return matching call rows ordered by insertion
   */
  List<LlmCall> findBySessionId(String sessionId);

  /**
   * Records one LLM call audit row.
   *
   * @param llmCall call audit row
   */
  @Override
  default void record(LlmCall llmCall) {
    save(llmCall);
  }
}
