# Quickstart: 验证 CLI 与持久化会话

## Prerequisites

- JDK 21
- Maven 3.9+
- 本地依赖缓存或企业内网 Maven 仓库
- 不需要公网和真实模型凭证即可执行轻命令及单元测试

## Validate Dependencies

```powershell
mvn -B -pl esentos-cli,esentos-channel-cli,esentos-storage dependency:tree
```

预期：Picocli、Spring Data JPA、Jackson 和 SQLite JDBC 均来自已锁定依赖；没有新增公共网络依赖。

## Run Harness

```powershell
mvn -B -pl esentos-core,esentos-storage,esentos-channel-cli,esentos-cli -am test
```

预期：Session 三元组幂等与隔离、schema 建表、消息 JSON 往返、CLI 退出和命令帮助测试全绿。

## Verify Command Surface

```powershell
java -jar esentos-boot/target/esentos-boot-*.jar --help
```

预期：可发现 12 个固定命令；执行帮助不创建完整 Spring 上下文。

## Full Gate

```powershell
mvn -B clean verify
```

预期：前序 Provider/ReAct 测试和本节测试全部通过，Spotless、Checkstyle、P3C、SpotBugs 与
Find Security Bugs 无新增问题。

## Manual Checks

- `esentos chat` 能完成多轮对话并由 `/quit` 正常退出。
- `init`、`profile list` 不启动 Spring；`chat`、`serve`、`gateway` 启动 Spring。
- 重命令启动日志显示发现的 JPA Repository 数量大于零。
- 切换入口后仍可读取同一 Profile 对应的 Session 存储。
