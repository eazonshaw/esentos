package com.esentos.tool.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SandboxContractTest {

  @Test
  @DisplayName("Sandbox 公共接口只暴露中立 enforce 动作")
  void sandboxContract_exposesOnlyNeutralEnforceMethod() {
    Method[] methods = Sandbox.class.getDeclaredMethods();

    assertEquals(1, methods.length);
    assertEquals("enforce", methods[0].getName());
    assertEquals(SandboxAction.class, methods[0].getParameterTypes()[0]);
  }

  @Test
  @DisplayName("Sandbox 公共契约不泄漏白名单_容器_microVM 词汇")
  void sandboxContract_doesNotLeakImplementationVocabulary() {
    String publicSurface =
        Sandbox.class.getName()
            + SandboxAction.class.getName()
            + ActionType.class.getName()
            + Arrays.toString(Sandbox.class.getDeclaredMethods())
            + Arrays.toString(SandboxAction.class.getRecordComponents())
            + Arrays.toString(ActionType.values());

    String normalized = publicSurface.toLowerCase(Locale.ROOT);

    assertFalse(normalized.contains("whitelist"));
    assertFalse(normalized.contains("container"));
    assertFalse(normalized.contains("microvm"));
    assertFalse(normalized.contains("image"));
  }
}
