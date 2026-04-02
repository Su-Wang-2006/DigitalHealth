# FrontEnd Architecture Spec

## Scope

This document defines the frontend layering rules for the Android app under `D:\DigitalHealth\FrontEnd`.

Target architecture:

- MVVM
- Repository Pattern
- Clean Architecture
- Hilt-based dependency injection

## Layer Structure

```text
presentation
|- activity
|- navigation
|- view
|- viewmodel
|- model
`- mapper

domain
|- entity
|- request
|- result
|- repository
`- usecase

data
|- datasource
|  |- local
|  `- remote
|- local
|  |- dao
|  |- entity
|  `- mapper
|- model
|- mapper
`- repository

core
|- database
|- network
|- session
`- util

di
`- hilt modules

app
`- application entry
```

## Dependency Direction

Allowed dependency direction:

```text
view -> viewmodel
viewmodel -> usecase
usecase -> domain repository interface
data repository impl -> datasource/local/remote
data repository impl -> domain repository interface
datasource -> data model / local entity
presentation mapper -> domain -> presentation model
data mapper -> data model/local entity -> domain
```

Disallowed dependency direction:

- `domain -> data`
- `domain -> presentation`
- `data -> presentation`
- `view -> repository`
- `viewmodel -> datasource`
- `presentation -> data.model`

## Layer Responsibilities

### presentation

Responsibilities:

- Compose UI
- UI state management
- screen navigation
- mapping domain models to UI models

Rules:

- `view` only talks to `viewmodel`
- `viewmodel` only talks to `usecase`
- `viewmodel` exposes `presentation.model` or Compose-friendly state
- no Retrofit, Room, DAO, DTO, or repository implementation access

### domain

Responsibilities:

- business entities
- business requests and results
- repository interfaces
- use cases

Rules:

- pure business layer
- no Android framework dependency
- no Retrofit/Room/DTO dependency
- no UI model dependency

### data

Responsibilities:

- repository implementations
- remote/local data access
- DTO definitions
- Room entity/DAO conversions
- mapping external data to domain

Rules:

- may depend on `domain`
- must not depend on `presentation`
- repository implementation is the only place that coordinates local and remote sources

### core

Responsibilities:

- Retrofit setup
- Room setup
- session/token storage
- reusable helpers

Rules:

- no business logic
- no screen-specific logic

### di

Responsibilities:

- Hilt modules
- binding interfaces to implementations
- providing framework-level singletons

Rules:

- do not place business logic here

## Model Separation

The project uses four model categories and they must stay separated:

1. `data.model`
   Remote DTOs and transport models.
2. `data.local.entity`
   Room persistence models.
3. `domain.entity/request/result`
   Business-facing models.
4. `presentation.model`
   UI-facing models and state payloads.

Mapping rules:

- `data -> domain` through `data.mapper` or `data.local.mapper`
- `domain -> presentation` through `presentation.mapper`
- do not skip layers by reusing DTOs directly in UI

## Standard Flow

Read flow:

```text
Composable
-> ViewModel
-> UseCase
-> Domain Repository Interface
-> Data Repository Impl
-> Remote/Local DataSource
-> Mapper
-> Domain Entity
-> Presentation Mapper
-> UI Model / UI State
```

Write flow:

```text
Composable event
-> ViewModel
-> Domain Request
-> UseCase
-> Domain Repository Interface
-> Data Repository Impl
-> Remote/Local DataSource
-> Domain Result
-> Presentation Mapper
-> UI State update
```

## Implementation Rules

When adding new features:

1. Add domain entity/request/result if the feature introduces business data.
2. Define repository interface in `domain.repository`.
3. Add use case in `domain.usecase`.
4. Implement repository in `data.repository`.
5. Add DTOs in `data.model` and Room entities in `data.local.entity` when needed.
6. Expose only UI-friendly state from `presentation.viewmodel`.
7. Inject dependencies with Hilt only.

## Anti-Patterns

The following are not allowed:

- importing `data.model` inside `presentation.view`
- importing `data.model` inside `domain`
- importing `presentation.*` inside `data`
- calling Retrofit directly from `ViewModel`
- calling DAO directly from `ViewModel`
- putting request-body construction logic inside `domain`
- using `AppGraph`-style manual service locator instead of Hilt

## Current Canonical Entry Points

- Application: `app/DigitalHealthApp.kt`
- Activity entry: `presentation/activity/MainActivity.kt`
- Navigation: `presentation/navigation/AppNavigation.kt`
- DI modules: `di/*.kt`

## Maintenance Note

If a future change compiles but introduces any forbidden cross-layer dependency, it should be treated as an architecture regression and corrected before merge.
