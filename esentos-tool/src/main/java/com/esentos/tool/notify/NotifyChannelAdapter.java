package com.esentos.tool.notify;

/**
 * Outbound notification contract: delivers one content payload to a configured target.
 *
 * <p>The contract deliberately carries no channel-specific vocabulary (webhook, SMTP, WeCom...) so
 * new channels can be added without changing the interface or callers.
 *
 * @author ESentOS Team
 */
public interface NotifyChannelAdapter {

  /**
   * Sends {@code content} to {@code target}.
   *
   * @param target resolved notification target from profile configuration
   * @param content full message content to deliver
   * @throws RuntimeException when the delivery fails; failures must not be swallowed
   */
  void send(NotifyTarget target, String content);
}
