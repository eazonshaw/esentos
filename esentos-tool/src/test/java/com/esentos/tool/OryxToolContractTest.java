package com.esentos.tool;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.esentos.core.tool.OryxTool;
import com.esentos.tool.builtin.FileTools;
import com.esentos.tool.builtin.HttpTools;
import com.esentos.tool.builtin.NotifyTools;
import com.esentos.tool.builtin.ShellTools;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Contract check over every registered tool: name, description and input schema must all be
 * present, otherwise Provider cannot translate the tool into function-calling format.
 *
 * @author ESentOS Team
 */
class OryxToolContractTest {

  @ParameterizedTest
  @MethodSource("allRegisteredTools")
  @DisplayName("每个工具的契约三件套都不能缺")
  void contractTripleMustNotBeMissing(OryxTool tool) {
    assertNotNull(tool.getName());
    assertNotNull(tool.getDescription());
    assertNotNull(tool.getInputSchema());
  }

  static Stream<OryxTool> allRegisteredTools() {
    TestSandbox sandbox = new TestSandbox(List.of(), Set.of(), Set.of());
    List<OryxTool> tools = new ArrayList<>();
    tools.addAll(new FileTools(sandbox).all());
    tools.add(new ShellTools(sandbox));
    tools.addAll(new HttpTools(sandbox).all());
    tools.add(new NotifyTools((target, content) -> {}, sandbox));
    return tools.stream();
  }
}
