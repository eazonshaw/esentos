package com.esentos.storage.llm;

/**
 * Records LLM calls on both success and failure paths.
 *
 * @author ESentOS Team
 */
@FunctionalInterface
public interface LlmCallRecorder {

  /**
   * Records one LLM call audit row.
   *
   * @param llmCall call audit row
   */
  void record(LlmCall llmCall);
}
