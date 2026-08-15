package com.esentos.tool.sandbox;

/**
 * Kind of side-effecting action that must pass sandbox enforcement.
 *
 * @author ESentOS Team
 */
public enum ActionType {
  /** 文件读写访问 */
  FILE_ACCESS,
  /** 命令执行 */
  SHELL_EXEC,
  /** HTTP 请求 */
  HTTP_REQUEST
}
