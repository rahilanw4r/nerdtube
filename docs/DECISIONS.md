# Technical decisions

## Milestone 1 — project skeleton
- Kotlin DSL with Kotlin 2.2.20 and the Compose compiler plugin.
- Android Gradle Plugin 8.13.0, Gradle 8.13 and JDK 17.
- Navigation Compose typed routes backed by Kotlin serialization.
- Defer dependency injection until repositories and feature dependencies exist.
- Use a restrained evergreen accent over neutral light and dark surfaces. Refine against real content during UI milestones.
- The Settings affordance is present; its functional screen is deferred to Milestone 7.
- No dataset models, importer, database or networking code is introduced here. Read the published DATA.md before Milestone 2.
