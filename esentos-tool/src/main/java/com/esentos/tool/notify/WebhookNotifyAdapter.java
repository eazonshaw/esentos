package com.esentos.tool.notify;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Generic HTTP webhook channel: posts {@code {"content": content}} as JSON to the configured URL.
 *
 * @author ESentOS Team
 */
public class WebhookNotifyAdapter implements NotifyChannelAdapter {

  private static final String KEY_URL = "url";
  private static final String BODY_CONTENT_KEY = "content";

  private final RestClient restClient;

  @SuppressFBWarnings("EI_EXPOSE_REP2")
  public WebhookNotifyAdapter(RestClient restClient) {
    this.restClient = restClient;
  }

  @Override
  public void send(NotifyTarget target, String content) {
    String url = target.config().get(KEY_URL);
    restClient
        .post()
        .uri(url)
        .contentType(MediaType.APPLICATION_JSON)
        .body(Map.of(BODY_CONTENT_KEY, content))
        .retrieve()
        .toBodilessEntity();
  }
}
