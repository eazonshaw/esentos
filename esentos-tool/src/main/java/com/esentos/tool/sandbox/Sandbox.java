package com.esentos.tool.sandbox;

/**
 * Contract for executing a side-effecting action under control.
 *
 * <p>Lesson 20 wires this interface call form into the built-in tools; the concrete {@code
 * WhitelistSandbox} implementation and {@code SandboxViolationException} land in lesson 24. The
 * signature stays neutral so heavier implementations (container, microVM) can slot in later.
 *
 * @author ESentOS Team
 */
public interface Sandbox {

  /**
   * Enforces the sandbox policy for one action.
   *
   * @param action action to check; enforcement failure must raise a runtime exception
   */
  void enforce(SandboxAction action);
}
