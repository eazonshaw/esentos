package com.esentos.storage.llm;

/**
 * Wraps storage failures while writing LLM call audit rows.
 *
 * @author ESentOS Team
 */
public class LlmCallStorageException extends RuntimeException {

  public LlmCallStorageException(String message, Throwable cause) {
    super(message, cause);
  }
}
