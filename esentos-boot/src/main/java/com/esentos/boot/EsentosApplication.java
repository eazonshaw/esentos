package com.esentos.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ESentOS application entry point.
 *
 * @author ESentOS Team
 */
@SpringBootApplication(scanBasePackages = "com.esentos")
@ConfigurationPropertiesScan(basePackages = "com.esentos")
public class EsentosApplication {

  public static void main(String[] args) {
    SpringApplication.run(EsentosApplication.class, args);
  }
}
