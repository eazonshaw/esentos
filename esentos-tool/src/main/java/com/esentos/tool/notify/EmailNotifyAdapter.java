package com.esentos.tool.notify;

import java.util.Map;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/**
 * Email channel: sends plain-text content over SMTP using the profile-configured relay.
 *
 * <p>Recipients come only from {@link NotifyTarget#config()}; model-supplied input can never change
 * the delivery target. Credentials are resolved from environment placeholders at profile load time
 * and never logged.
 *
 * @author ESentOS Team
 */
public class EmailNotifyAdapter implements NotifyChannelAdapter {

  static final String DEFAULT_SUBJECT = "ESentOS 通知";
  private static final String KEY_HOST = "host";
  private static final String KEY_PORT = "port";
  private static final String KEY_USERNAME = "username";
  private static final String KEY_PASSWORD = "password";
  private static final String KEY_FROM = "from";
  private static final String KEY_TO = "to";
  private static final String KEY_SUBJECT = "subject";
  private static final String PROTOCOL_SMTP = "smtp";

  @Override
  public void send(NotifyTarget target, String content) {
    Map<String, String> config = target.config();
    // H4-① 24 节接线：Sandbox.enforce(SMTP 白名单, host) —— SMTP 外发目标白名单语义由 Sandbox 节定。
    JavaMailSenderImpl sender = new JavaMailSenderImpl();
    sender.setHost(config.get(KEY_HOST));
    sender.setPort(Integer.parseInt(config.get(KEY_PORT)));
    sender.setUsername(config.get(KEY_USERNAME));
    sender.setPassword(config.get(KEY_PASSWORD));
    sender.setProtocol(PROTOCOL_SMTP);

    SimpleMailMessage message = new SimpleMailMessage();
    message.setFrom(config.get(KEY_FROM));
    message.setTo(config.get(KEY_TO));
    message.setSubject(config.getOrDefault(KEY_SUBJECT, DEFAULT_SUBJECT));
    message.setText(content);
    sender.send(message);
  }
}
