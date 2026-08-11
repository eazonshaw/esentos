package com.esentos.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ESentOS application entry point.
 *
 * @author ESentOS Team
 */
@SpringBootApplication(scanBasePackages = "com.esentos")
public class EsentosApplication {

  public static void main(String[] args) {
    SpringApplication.run(EsentosApplication.class, args);
  }
}
