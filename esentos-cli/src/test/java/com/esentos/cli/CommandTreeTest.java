package com.esentos.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

class CommandTreeTest {

  @Test
  @DisplayName("顶层帮助暴露固定命令树")
  void help_listsTopLevelCommands() {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    CommandLine commandLine = new CommandLine(new EsentosCommand());
    commandLine.setOut(new PrintWriter(new PrintStream(output)));

    int exitCode = commandLine.execute("--help");
    String help = output.toString();

    assertEquals(0, exitCode);
    assertTrue(help.contains("chat"));
    assertTrue(help.contains("profile"));
    assertTrue(help.contains("provider"));
    assertTrue(help.contains("tool"));
    assertTrue(help.contains("session"));
    assertTrue(help.contains("init"));
  }

  @Test
  @DisplayName("profile list 可被发现")
  void profileList_isDiscoverable() {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    CommandLine commandLine = new CommandLine(new EsentosCommand());
    commandLine.setOut(new PrintWriter(new PrintStream(output)));

    int exitCode = commandLine.execute("profile", "--help");

    assertEquals(0, exitCode);
    assertTrue(output.toString().contains("list"));
  }
}
