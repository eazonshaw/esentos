package com.esentos.cli;

import java.nio.file.Files;
import java.nio.file.Path;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * ESentOS Picocli entry point.
 *
 * @author ESentOS Team
 */
@Command(
    name = "esentos",
    mixinStandardHelpOptions = true,
    version = "ESentOS 0.1.0",
    subcommands = {
      EsentosCommand.ChatCommand.class,
      EsentosCommand.ServeCommand.class,
      EsentosCommand.GatewayCommand.class,
      EsentosCommand.StatusCommand.class,
      EsentosCommand.ProfileCommand.class,
      EsentosCommand.ProviderCommand.class,
      EsentosCommand.ToolCommand.class,
      EsentosCommand.SessionCommand.class,
      EsentosCommand.InitCommand.class
    })
public final class EsentosCommand implements Runnable {

  public static void main(String[] args) {
    int exitCode = new CommandLine(new EsentosCommand()).execute(args);
    System.exit(exitCode);
  }

  @Override
  public void run() {
    CommandLine.usage(this, System.out);
  }

  @Command(name = "chat", description = "Start an interactive Agent conversation.")
  static final class ChatCommand implements Runnable {

    @Option(names = "--profile", defaultValue = "default")
    private String profileName;

    @Override
    public void run() {
      System.out.println("chat requires the runtime bootstrap; profile=" + profileName);
    }
  }

  @Command(name = "serve", description = "Start the Web Service mode.")
  static final class ServeCommand implements Runnable {

    @Override
    public void run() {
      System.out.println("serve runtime bootstrap is not available in this module yet.");
    }
  }

  @Command(name = "gateway", description = "Start the gateway mode.")
  static final class GatewayCommand implements Runnable {

    @Override
    public void run() {
      System.out.println("gateway runtime bootstrap is not available in this module yet.");
    }
  }

  @Command(name = "status", description = "Show local ESentOS status.")
  static final class StatusCommand implements Runnable {

    @Override
    public void run() {
      System.out.println("ESentOS status: local CLI available");
    }
  }

  @Command(
      name = "profile",
      mixinStandardHelpOptions = true,
      subcommands = {
        ProfileListCommand.class,
        ProfileCreateCommand.class,
        ProfileShowCommand.class,
        ProfileDeleteCommand.class
      })
  static final class ProfileCommand implements Runnable {

    @Override
    public void run() {
      CommandLine.usage(this, System.out);
    }
  }

  @Command(name = "list", description = "List local Profiles.")
  static final class ProfileListCommand implements Runnable {

    @Override
    public void run() {
      Path directory = Path.of(".esentos", "profiles");
      if (!Files.isDirectory(directory)) {
        return;
      }
      try (var paths = Files.list(directory)) {
        paths.map(Path::getFileName).sorted().forEach(System.out::println);
      } catch (java.io.IOException exception) {
        throw new CommandLine.ExecutionException(
            new CommandLine(this), "Failed to list profiles", exception);
      }
    }
  }

  @Command(name = "create", description = "Create a local Profile.")
  static final class ProfileCreateCommand implements Runnable {

    @Parameters(index = "0")
    private String name;

    @Override
    public void run() {
      System.out.println("Profile creation requested: " + name);
    }
  }

  @Command(name = "show", description = "Show a local Profile.")
  static final class ProfileShowCommand implements Runnable {

    @Parameters(index = "0")
    private String name;

    @Override
    public void run() {
      System.out.println("Profile: " + name);
    }
  }

  @Command(name = "delete", description = "Delete a local Profile.")
  static final class ProfileDeleteCommand implements Runnable {

    @Parameters(index = "0")
    private String name;

    @Override
    public void run() {
      System.out.println("Profile deletion requested: " + name);
    }
  }

  @Command(name = "provider", subcommands = ProviderListCommand.class)
  static final class ProviderCommand implements Runnable {

    @Override
    public void run() {
      CommandLine.usage(this, System.out);
    }
  }

  @Command(name = "list", description = "List registered Providers.")
  static final class ProviderListCommand implements Runnable {

    @Override
    public void run() {
      System.out.println("No Providers registered.");
    }
  }

  @Command(name = "tool", subcommands = ToolListCommand.class)
  static final class ToolCommand implements Runnable {

    @Override
    public void run() {
      CommandLine.usage(this, System.out);
    }
  }

  @Command(name = "list", description = "List registered Tools.")
  static final class ToolListCommand implements Runnable {

    @Override
    public void run() {
      System.out.println("No Tools registered.");
    }
  }

  @Command(name = "session", subcommands = SessionListCommand.class)
  static final class SessionCommand implements Runnable {

    @Override
    public void run() {
      CommandLine.usage(this, System.out);
    }
  }

  @Command(name = "list", description = "List persisted Sessions.")
  static final class SessionListCommand implements Runnable {

    @Override
    public void run() {
      System.out.println("Session listing requires the storage runtime.");
    }
  }

  @Command(name = "init", description = "Initialize a local ESentOS workspace.")
  static final class InitCommand implements Runnable {

    @Override
    public void run() {
      try {
        Files.createDirectories(Path.of(".esentos", "profiles"));
        Files.createDirectories(Path.of(".esentos", "skills"));
        System.out.println("Initialized .esentos/");
      } catch (java.io.IOException exception) {
        throw new CommandLine.ExecutionException(
            new CommandLine(this), "Failed to initialize workspace", exception);
      }
    }
  }
}
