# Agent Development Guide

这份文档面向后续参与开发的 agent，用来快速理解 `sensitive-word` 的架构和改造边界。项目当前是 Java 8 + Maven 的敏感词检测库，核心算法是基于 Trie/DFA 思路的逐字符扫描。

## 项目概览

- 坐标：`com.github.houbb:sensitive-word:0.29.5`
- 构建：Maven，Java 8
- 核心能力：敏感词判断、查找第一个、查找全部、替换、白名单、黑名单、动态增删词、文本归一化、邮箱/URL/数字/IPv4 检测、标签、结果条件过滤。
- 默认词库：通过 `sensitive-word-data` 依赖提供，当前仓库本身没有 `src/main/resources` 词库文件。
- 许可证：Apache-2.0，见 [LICENSE.txt](../LICENSE.txt)。

## 目录地图

```text
src/main/java/com/github/houbb/sensitive/word/
  api/                 可插拔接口：词库、检测、替换、格式化、标签、上下文等
  bs/                  builder/service 门面：SensitiveWordBs、SensitiveWordContext
  core/                对外 helper 与核心扫描实现
  support/
    allow/             白名单来源
    deny/              黑名单来源
    data/              Trie 词库结构
    check/             普通词、数字、邮箱、URL、IPv4 检测策略
    combine/           组合策略：检测组合、格式化组合、黑白名单组合
    format/            字符归一化策略
    ignore/            匹配过程中可跳过的字符
    replace/           替换策略
    result/            结果模型与结果转换
    resultcondition/   匹配后过滤条件
    tag/               敏感词标签
    warmup/            预热
  utils/               内部工具
src/test/java/...      行为样例、回归测试、bug case
src/test/resources/    测试词库
doc/issues/            历史需求和 roadmap
```

## 核心调用链

典型用法：

```java
SensitiveWordBs wordBs = SensitiveWordBs.newInstance()
        .wordDeny(myDeny)
        .wordAllow(myAllow)
        .init();

boolean hit = wordBs.contains(text);
List<String> words = wordBs.findAll(text);
String masked = wordBs.replace(text);
```

初始化流程：

1. `SensitiveWordBs.newInstance()` 创建配置对象。
2. 链式配置写入开关和策略，例如 `ignoreCase`、`wordDeny`、`wordAllow`、`wordReplace`。
3. `init()` 生成 `SensitiveWordContext`。
4. `wordFormatCombine.initWordFormat(context)` 生成字符格式化组合。
5. `wordAllowDenyCombine` 读取黑白名单。
6. `IWordData.initWordData(...)` 构建黑名单和白名单 Trie。
7. `wordCheckCombine.initWordCheck(context)` 组合普通词、数字、邮箱、URL、IPv4 等检测策略。

检测流程：

1. `SensitiveWordBs.contains/findAll/findFirst/replace` 委托给 `ISensitiveWord`。
2. 默认实现是 `core/SensitiveWord.java`。
3. `SensitiveWord.innerSensitiveWords(...)` 先通过 `wordFormatText.format(text, context)` 建立原字符到归一化字符的映射。
4. 从每个起始下标调用 `context.sensitiveCheck().sensitiveCheck(i, checkContext)`。
5. 普通敏感词由 `WordCheckWord` 查询黑白名单 Trie。
6. 命中时比较白名单长度和黑名单长度：白名单覆盖更长则跳过，否则记录黑名单命中。
7. `wordResultCondition.match(...)` 做二次过滤，例如英文整词匹配。
8. `replace(...)` 先找全部命中，再由 `IWordReplace` 逐段替换。

## 关键类说明

- `SensitiveWordBs`：最重要的门面类。新增能力通常需要在这里暴露配置入口，并在 `initContext()` 或组合策略里接入。
- `SensitiveWordContext` / `IWordContext`：运行时上下文。检测过程只通过上下文读取策略和开关。
- `SensitiveWord`：核心扫描器。除非要改整体匹配语义，否则尽量不要直接改这里。
- `WordDataTree` / `WordDataTreeNode`：Trie 实现，支持初始化、动态新增、动态删除。线程安全依赖同步写和整棵树替换。
- `WordCheckWord`：普通敏感词检测。处理忽略字符、重复字、黑白名单长度竞争、fail fast。
- `WordFormatCombine`：根据配置拼装字符归一化链，当前顺序是英文样式、大小写、全半角、数字样式、繁简体。
- `WordDenySystem` / `WordAllowSystem`：读取默认系统词库。资源实际来自依赖包。

## 扩展点

新增业务词库：

- 实现 `IWordDeny.deny()` 返回黑名单。
- 实现 `IWordAllow.allow()` 返回白名单。
- 通过 `SensitiveWordBs.newInstance().wordDeny(...).wordAllow(...).init()` 注入。

新增检测类型：

- 实现 `IWordCheck`，通常继承 `AbstractWordCheck`。
- 在 `support/check/WordChecks` 增加工厂方法。
- 在 `support/combine/check/WordCheckCombine` 或自定义 `IWordCheckCombine` 中接入。
- 在 `SensitiveWordBs` 增加开关和注入点时，同步更新 `IWordContext` / `SensitiveWordContext`。

新增文本归一化：

- 实现 `IWordFormat` 或 `IWordFormatText`。
- 简单字符级转换放进 `support/format`。
- 需要整段文本映射关系的转换放进 `support/format/mapping`。
- 接入 `WordFormatCombine` 时要注意顺序，顺序变化会影响命中结果。

新增替换方式：

- 实现 `IWordReplace.replace(StringBuilder, String, IWordResult, IWordContext)`。
- 在 `WordReplaces` 增加工厂方法。
- 用 `SensitiveWordBs.wordReplace(...)` 注入。

新增命中过滤：

- 实现 `IWordResultCondition`。
- 适合做英文整词、标签过滤、上下文过滤等匹配后判定。
- 接入 `WordResultConditions` 方便复用。

新增标签能力：

- 实现 `IWordTag`。
- 标签文件格式可参考 README 的“敏感词标签”章节和 `src/test/resources/dict_tag_test.txt`。
- 结果侧可使用 `WordResultHandlerWordTags` / `WordTagsDto`。

## 行为开关

`SensitiveWordBs` 的默认值对行为影响很大：

- `ignoreCase = true`：忽略大小写。
- `ignoreWidth = true`：忽略全角/半角。
- `ignoreNumStyle = true`：数字样式归一化。
- `ignoreChineseStyle = true`：繁简体归一化，依赖 `opencc4j`。
- `ignoreEnglishStyle = true`：英文变形归一化。
- `ignoreRepeat = false`：默认不忽略重复字符。
- `wordFailFast = true`：单个起点遇到命中后快速失败，不继续找更长候选。
- `enableWordCheck = true`：默认开启普通敏感词。
- `enableNumCheck/email/url/ipv4 = false`：默认关闭额外检测。

改默认值属于行为破坏，必须补充回归测试并在 README/CHANGE_LOG 说明。

## 测试策略

优先跑：

```bash
mvn test
```

聚焦单测：

```bash
mvn -Dtest=SensitiveWordBsTest test
mvn -Dtest=SensitiveWordBsUserDefineTest test
mvn -Dtest=SensitiveWordBsAllowTest test
```

新增能力建议至少覆盖：

- 默认配置下是否保持兼容。
- 自定义黑名单和白名单。
- `contains/findFirst/findAll/replace` 四类入口中受影响的入口。
- 大小写、全半角、数字样式、繁简体、重复字、忽略字符等绕过场景。
- 动态 `addWord/removeWord/addWordAllow/removeWordAllow`，如果改动了 Trie 或词库初始化。

## 前端化改造路线

用户当前目标是“基于 sensitive-word 开发纯前端违禁词校验”。建议不要直接照搬 Java 全量能力，先按阶段迁移。

第一阶段，最小可用 TypeScript 核心：

- `SensitiveWord` 类：对外提供 `contains`、`findFirst`、`findAll`、`replace`。
- `WordDataTree`：用 `Map<string, TrieNode>` 实现 Trie。
- `WordResult`：保留 `word`、`startIndex`、`endIndex`、`type`。
- `WordDeny` / `WordAllow`：接受数组、异步 JSON、远程加载结果。
- 基础归一化：大小写、全半角、数字常见写法。

第二阶段，插件化能力：

- 忽略字符，例如空格、标点、零宽字符。
- 英文整词匹配，避免 `have` 命中 `av` 一类误伤。
- URL、邮箱、手机号、IPv4 检测。
- 标签和分类返回。
- 动态增删词。

第三阶段，生产化：

- 词库按业务拆包，支持懒加载和版本号。
- Web Worker 构建 Trie，避免大词库阻塞主线程。
- 支持 ESM/CJS 打包，输出类型声明。
- 与后端共用词库格式，但前端结果只做提示，最终拦截仍以后端为准。

## 注意事项

- 仓库里部分中文注释在 PowerShell 默认读取时可能显示乱码，源码文件本身不要做无意义编码重写。
- `cgit.bat` / `cgit.sh` 会自动拉取、提交、推送，开发时不要运行。
- `src/test/resources` 中的词库是测试数据，不等同默认生产词库。
- `SensitiveWordHelper` 持有静态默认实例，适合简单调用；涉及自定义词库时优先用 `SensitiveWordBs`。
- 修改组合策略时要留意执行顺序，格式化、检测、结果条件的顺序都会影响命中。
- 纯前端方案不能作为最终安全边界，词库和逻辑会暴露，应配合服务端二次校验。
