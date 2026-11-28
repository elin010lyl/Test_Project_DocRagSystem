---
alwaysApply: true
---

# 软件开发综合项目实训 Skills

本项目已安装《软件开发综合项目实训》课程技能包。

- npm 包：`@dedeguo/software-project-training-skills`
- 安装版本：`0.1.0`
- Skills 目录：`.trae/skills/`

## 基本使用规则

处理用户任务前，先判断任务是否与下方某个 Skill 的适用场景匹配。

匹配时必须：

1. 读取对应的 `.trae/skills/<skill-name>/SKILL.md`；
2. 根据需要读取该 Skill 下的 `references/`、`scripts/` 或其他资源；
3. 遵循 Skill 中规定的流程、约束和输出要求；
4. 优先读取用户已经提供的项目材料、需求文档、设计文档和代码；
5. 不把 AI 推测写成用户已经确认的事实；
6. 不虚构调研、用户访谈、教师意见、业务规则或项目数据；
7. 信息不足时明确标注“待确认”，不要自行补齐关键事实；
8. 不得因为使用了 Skill 而忽略用户当前的明确要求。

## 已安装 Skills

| Skill | 适用场景 |
| --- | --- |
| `requirements-analysis` | Guide students from an approved project proposal to clear roles, scenarios, functional requirements, workflows, business rules, exceptions, and testable acceptance criteria. Use when a student needs to elicit, organize, review, or revise requirements; resolve omissions or contradictions; control course-project scope; or draft and complete a Chinese 《需求分析说明书》. |
| `requirements-review` | Review a Chinese course-project 《项目选题立项书》 and 《需求分析说明书》 together from a reviewer perspective. Use before submission to find contradictions, omissions, unsupported claims, broken business flows, untestable requirements, and features that exceed the approved scope or course schedule, then guide students through prioritized self-correction without inventing or silently rewriting requirements. |
| `system-design` | Guide students from an approved project proposal and requirements specification to a feasible, traceable, and internally consistent course-project system design. Use when a student needs to compare or select technical solutions; design architecture, functional modules, UI page flows, databases, APIs, permissions, business states, deployment, quality, or security; connect requirements to implementation; revise incomplete design materials; or draft and complete a Chinese 《系统设计说明书》 before coding. |
| `system-design-review` | Review a course-project system design and Chinese 《系统设计说明书》 against the approved proposal, requirements specification, prototypes, database design or scripts, API documentation, permissions, business states, deployment constraints, and traceability. Use before coding, submission, or design baselining to find unsupported scope, missing design links, technical infeasibility, architecture or module defects, UI flow gaps, data and transaction risks, API inconsistencies, authorization vulnerabilities, invalid state transitions, untestable quality claims, and contradictions across design artifacts; classify evidence-based issues, guide impact analysis and re-review, and determine whether the design is ready to become a baseline. |
| `topic-selection` | Helps students choose, compare, refine, and review course project topics by clarifying users, real problems, business loops, scope, individual workload, and feasibility. Invoke when a student has no topic, several candidates, an oversized idea, an AI-project idea, or needs content for a project proposal. |

## Skill 选择原则

- 用户明确指定 Skill 时，优先读取指定 Skill。
- 用户未指定时，根据各 Skill 的 `description` 自动匹配。
- 只读取与当前任务相关的 Skill，不要机械加载全部 Skills。
- 多个 Skill 同时适用时，先使用上游阶段 Skill，再使用下游阶段 Skill。
- 评审类 Skill 主要用于检查和提出修改建议，不替学生或教师做最终决定。

## 当前技能清单

1. `requirements-analysis`
2. `requirements-review`
3. `system-design`
4. `system-design-review`
5. `topic-selection`

## 显式调用示例

用户可以使用以下方式明确指定技能：

```text
使用 topic-selection Skill 帮我比较三个项目选题。
```

```text
使用 requirements-analysis Skill 帮我梳理需求。
```

```text
使用 requirements-review Skill 检查立项书和需求分析说明书。
```

## 更新说明

当课程技能包升级后，可在项目根目录重新运行：

```bash
npx @dedeguo/software-project-training-skills@latest
```

安装器只覆盖本技能包中同名的 Skill，不会删除用户自行创建的其他 Skills。
