# Agent Development Notes

本仓库是 `houbb/sensitive-word` 的 Java/Maven 敏感词检测库。后续 agent 开发前请先读：

- [README.md](README.md)：用户侧能力、配置示例、历史说明。
- [doc/AGENT_DEVELOPMENT_GUIDE.md](doc/AGENT_DEVELOPMENT_GUIDE.md)：面向 agent 的架构、调用链、扩展点、测试建议。

## 快速定位

- `src/main/java/com/github/houbb/sensitive/word/bs/SensitiveWordBs.java`：对外配置与生命周期门面，通常从这里理解能力开关。
- `src/main/java/com/github/houbb/sensitive/word/core/SensitiveWord.java`：核心扫描流程。
- `src/main/java/com/github/houbb/sensitive/word/support/data/WordDataTree.java`：Trie 词库结构。
- `src/main/java/com/github/houbb/sensitive/word/support/check/WordCheckWord.java`：普通敏感词匹配逻辑。
- `src/main/java/com/github/houbb/sensitive/word/api/`：所有可插拔接口。
- `src/test/java/com/github/houbb/sensitive/word/`：行为样例和回归测试。

## 开发规则

- 保持 Java 8 兼容，项目由 `pom.xml` 的 `project.compiler.level` 控制。
- 优先沿用现有接口和 `support/*` 工厂类，不要直接在核心扫描里堆新分支。
- 新能力应补充对应测试，优先放在现有能力目录下，例如 `bs`、`support`、`bugs`。
- 词库来源要可替换：默认系统词库来自依赖 `sensitive-word-data`，业务词库应通过 `IWordDeny` / `IWordAllow` 注入。
- 不要运行 `cgit.bat` / `cgit.sh` 做提交，它们会 `git add .` 并推送。

## 常用命令

```bash
mvn test
mvn -Dtest=SensitiveWordBsTest test
mvn clean package
```

## 前端化方向

如果目标是基于本项目做纯前端违禁词校验，建议先抽取最小能力闭环：词库加载、文本归一化、Trie 构建、`contains/findAll/replace`。邮箱、URL、IPv4、标签、繁简转换等能力可作为第二阶段插件化实现。
