package com.esentos.cli;

import picocli.CommandLine.Command;

/**
 * ESentOS command-line entry point.
 *
 * @author ESentOS Team
 */
@Command(name = "esentos", mixinStandardHelpOptions = true, version = "ESentOS 0.1.0")
public final class EsentosCommand implements Runnable {

  @Override
  public void run() {
    throw new UnsupportedOperationException("ESentOS CLI commands are not implemented yet.");
  }
}
