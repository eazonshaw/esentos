package com.esentos.channel.cli;

import picocli.CommandLine.Command;

/**
 * ESentOS channel command-line entry point.
 *
 * @author ESentOS Team
 */
@Command(name = "esentos-channel", mixinStandardHelpOptions = true, version = "ESentOS 0.1.0")
public final class EsentosChannelCli implements Runnable {

  @Override
  public void run() {
    throw new UnsupportedOperationException(
        "ESentOS channel CLI commands are not implemented yet.");
  }
}
