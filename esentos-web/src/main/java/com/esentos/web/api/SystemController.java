package com.esentos.web.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * System status endpoint for the foundation phase.
 *
 * @author ESentOS Team
 */
@RestController
@RequestMapping("/api/v1/system")
public class SystemController {

  @GetMapping("/status")
  public ApiResponse<Map<String, String>> status() {
    return ApiResponse.ok(
        Map.of(
            "application", "esentos",
            "phase", "foundation",
            "egressPolicy", "deny-by-default"));
  }
}
