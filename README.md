# test-dataAuthorityControl

数据权限控制测试项目，基于 Spring Boot 实现数据权限管理。

## 技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 3.x | 后端框架 |
| Java | 25 | JDK 版本 |
| MySQL | 8.x | 数据库 |
| MyBatis | 3.x | ORM 框架 |
| Maven | 3.x | 构建工具 |

## 项目架构

```mermaid
graph TB
    User[用户请求] --> Interceptor[权限拦截器]
    Interceptor --> Filter[数据权限过滤器]
    Filter --> Check{权限校验}
    
    Check -->|有权限| Service[业务逻辑层]
    Check -->|无权限| Error[返回权限错误]
    
    Service --> Mapper[数据访问层]
    Mapper --> DB[(MySQL数据库)]
    
    subgraph 权限控制层
        Interceptor
        Filter
        Check
    end
```

## 功能介绍

- **权限拦截**：基于 AOP 实现请求权限拦截
- **数据过滤**：动态拼接 SQL 实现数据行级权限控制
- **角色管理**：支持基于角色的数据权限分配

## 快速开始

```bash
# 编译
mvn clean compile

# 运行
mvn spring-boot:run
```

## 构建信息

```bash
mvn clean package
```
