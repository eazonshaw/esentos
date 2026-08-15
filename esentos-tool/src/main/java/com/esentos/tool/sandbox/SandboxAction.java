package com.esentos.tool.sandbox;

/**
 * One side-effecting action submitted for sandbox enforcement.
 *
 * <p>The target is a plain string whose meaning is decided by {@link ActionType} (path, command, or
 * URL). The record deliberately carries no whitelist/container/microVM wording.
 *
 * @param type action kind
 * @param target action target as a plain string
 * @author ESentOS Team
 */
public record SandboxAction(ActionType type, String target) {}
