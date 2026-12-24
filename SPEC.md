# SPEC.md - test-dataAuthorityControl

## 1. Project Overview

- **Project Name**: test-dataAuthorityControl
- **Project Type**: Maven Java Project (Spring Boot)
- **Description**: 数据权限控制测试项目，基于Spring Boot实现数据权限管理。
- **Location**: /Users/junw/Documents/GitHub/test-dataAuthorityControl
- **Tech Stack**: Spring Boot 4.2.1 + Java 25 + MyBatis-Plus 3.5.19 + JSqlParser 5.4 + MySQL

## 2. Architecture

```mermaid
graph TB
    subgraph Controller["控制器层"]
        API[API接口]
    end

    subgraph Service["服务层"]
        DataScopeService[数据权限服务]
    end

    subgraph Interceptor["拦截器层"]
        MyInterceptor[自定义拦截器]
        MybatisPlusInterceptor[MyBatis拦截器]
        DataPermissionHandler[数据权限处理器]
    end

    subgraph Config["配置层"]
        DataScope[数据范围配置]
        DataPermission[数据权限注解]
    end

    subgraph Storage["存储层"]
        MySQL[(MySQL)]
    end

    API --> DataScopeService
    DataScopeService --> MyInterceptor
    MyInterceptor --> MybatisPlusInterceptor
    MybatisPlusInterceptor --> DataPermissionHandler
    DataPermissionHandler --> MySQL
    DataScopeService --> DataScope
    DataScopeService --> DataPermission
```

## 3. Project Structure

```
test-dataAuthorityControl/
├── pom.xml
├── SPEC.md
├── README.md
├── src/main/java/wo1261931780/stdataAuthorityControl/
│   ├── StDataAuthorityControlApplication.java
│   └── config/
│       ├── myInterceptor.java                # @Configuration：注册数据权限拦截器 + 分页拦截器
│       ├── MyDataPermissionInterceptor.java  # MyBatis-Plus InnerInterceptor，改写 SELECT 的 WHERE
│       ├── MyDataPermissionHandler.java      # 基础版：creator_code = 当前用户
│       ├── MyDataPermissionHandler2.java     # 进阶版：ALL / DEPT(IN) / MYSELF
│       ├── UserDataPermission.java           # 标记需要数据权限的方法注解
│       ├── DataPermission.java               # 角色枚举（数据管理员/审核员/业务员）
│       ├── DataScope.java                    # 数据范围枚举（ALL/DEPT/MYSELF）
│       └── DataPermissionMapper.java         # 示例 Mapper
├── src/main/resources/
│   └── application.properties
└── src/test/java/wo1261931780/stdataAuthorityControl/
    ├── StDataAuthorityControlApplicationTests.java
    └── config/
        ├── DataPermissionTestMapper.java
        ├── MyDataPermissionHandlerTest.java
        ├── MyDataPermissionHandler2Test.java
        └── MyDataPermissionInterceptorTest.java
```

## 4. Technology Stack

- Java 25
- Spring Boot 4.2.1
- MyBatis-Plus 3.5.19（`mybatis-plus-spring-boot4-starter`、`mybatis-plus-jsqlparser`）
- JSqlParser 5.4（与 `mybatis-plus-jsqlparser:3.5.19` 的依赖版本一致，pom 显式锁定 5.4）
- MySQL（`mysql-connector-j`，runtime）
- Hutool 5.8.48
- Lombok 1.18.48

## 5. Key Features

- 数据权限拦截器：`MyDataPermissionInterceptor` 实现 MyBatis-Plus `InnerInterceptor`，用 JSqlParser 改写 SELECT 的 WHERE
- 权限注解：`@UserDataPermission` 只对标注的 Mapper 方法生效，未标注方法保持原 WHERE
- 基础版处理器：追加 `<表别名或表名>.creator_code = 'demo-user'`；原 WHERE 为 null 时以 `1 = 1` 为基底
- 进阶版处理器：按角色范围 ALL（不过滤）/ DEPT（`IN (...)` 部门用户列表）/ MYSELF（`= 当前用户`）
- 无权兜底：Mapper 类/方法不存在、无法解析出主表、statementId 非法时返回 `1 = 2`
- 非 SELECT 语句（INSERT/UPDATE/DELETE）不处理、原样放行
- UNION（`SetOperationList`）的每个 PlainSelect 分支分别追加条件

## 6. Build Commands

```bash
mvn clean compile     # 编译
mvn -q test           # 单元测试（不依赖 MySQL）
mvn clean package     # 打包
mvn clean install     # 安装
```

## 7. Gitignore

Standard Java gitignore covering:
- Compiled class files (*.class)
- Log files (*.log)
- Package archives (*.jar, *.war, etc.)
- IDE files (.idea, .iml)
- OS files (.DS_Store)
- Maven target/

## 8. Testing

```bash
cd /Users/junw/Documents/GitHub/test-dataAuthorityControl && mvn -q test
```

共 4 个测试类 19 个用例，全部纯单元测试（不依赖数据库等外部服务）：

- `StDataAuthorityControlApplicationTests`（1）：`contextLoads`，测试属性排除 `DataSourceAutoConfiguration`
- `MyDataPermissionHandlerTest`（6）：无 WHERE 拼接、已有 WHERE 用 AND 保留、表别名前缀、未标注方法不处理、未知 Mapper 类/方法返回 `1 = 2`
- `MyDataPermissionHandler2Test`（5）：默认角色 MYSELF、ALL 不过滤、DEPT 生成 `IN (...)`、自定义用户、未标注方法不处理
- `MyDataPermissionInterceptorTest`（7）：普通 SELECT 改写、UNION ALL 各分支改写、未标注 SELECT 不改写、UPDATE/DELETE 不处理、`beforeQuery` 改写 SELECT 的 BoundSql / 放行 UPDATE

## 9. Known Issues

**已修复（2026-12-24）：JSqlParser 版本不兼容导致 `ItemsList` / `SelectBody` 缺失**

- 原问题：源码引用 `net.sf.jsqlparser.expression.operators.relational.ItemsList`、`net.sf.jsqlparser.statement.select.SelectBody`，而 JSqlParser 5.x 已移除这两个类（`MyDataPermissionHandler` / `MyDataPermissionHandler2` / `MyDataPermissionInterceptor`）。
- 版本对齐：MyBatis-Plus 3.5.19 的 `mybatis-plus-jsqlparser:3.5.19` 依赖 **JSqlParser 5.4**；pom 的 `dependencyManagement` 与直接依赖均锁定 5.4，`mvn dependency:tree` 确认无版本冲突。
- 修复做法：
  - `MyDataPermissionInterceptor`：删除 `SelectBody`，直接判断 `PlainSelect` / `SetOperationList`（其子项类型为 `Select`）；`beforeQuery` 第一参数修正为 `org.apache.ibatis.executor.Executor` 并恢复 `@Override`；覆写 `processInsert/processUpdate/processDelete` 为空实现，非 SELECT 语句原样放行。
  - `MyDataPermissionHandler`：清理旧 API 的未使用 import；恢复提交 `b206968` 注释 `SecurityUtils` 时误删的 `return new AndExpression(where, usesEqualsTo);`，带注解查询真正追加 `creator_code = 'demo-user'`，不再一律落到 `1 = 2`；未知 Mapper 类改为返回 `1 = 2` 而非抛异常。
  - `MyDataPermissionHandler2`：按 JSqlParser 5.4 API 重写为可运行实现（ALL / DEPT / MYSELF）。DEPT 分支用 `ParenthesedExpressionList`（`ExpressionList` 的子类，输出带括号的 IN 列表）替代已移除的 `ItemsList`；用户编码、角色编码、部门用户列表通过 `Supplier` 注入（默认 demo 用户、DATA_OPERATOR），不依赖安全框架或远程服务。
  - `myInterceptor.java`：恢复为生效的 `@Configuration`，注册 `MyDataPermissionInterceptor`（注入 `MyDataPermissionHandler`）并加入 `MybatisPlusInterceptor`，同时挂载 `PaginationInnerInterceptor(DbType.MYSQL)`。
  - 测试：`contextLoads` 排除 `DataSourceAutoConfiguration`，不依赖外部 MySQL；新增 3 个单元测试类共 18 个用例。

**已修复（2026-04-23）：编译失败 - "compact source file" 错误**

- 问题原因：`MyBatisPlusInterceptorConfig.java` 首行存在空行/格式问题，导致 "compact source file should not have package declaration" 错误。
- 处理：已删除该文件，拦截器配置保留在 `myInterceptor.java`（2026-12-24 已恢复为生效的 `@Configuration`）。

## 10. Last Updated

2026-12-24
