# core/testing

`core/testing` holds the test doubles for the domain: `Fixtures`, the sample data, and the in-memory fake repositories that
seed from it. Tests and previews use it directly, and `shared` binds the fakes at runtime until each real repository
lands. Nothing here talks to the network or to storage.

## Dependency rule

`core/testing` depends only on `core/domain`, kotlinx-coroutines-core, kotlinx-datetime and paging-common (declared in
`module.yaml`). Its test libraries (`kotlinx-coroutines-test` and `paging-testing`) sit under `test-dependencies`. No Koin,
Compose or other test library goes in `dependencies`, so tests, previews and app code can all use it.

## Seeding a fake

Every fake takes its starting data as constructor parameters, defaulting to `Fixtures`. Pass your own lists to test an
edge case, or pass `FakeSession(AuthState.Guest)` to test guest behaviour.

## Switching to real

`shared/src/di/RepositoryModule.kt` holds `repositoryModule`, with one line per repository. To switch one to the real
implementation, change its line there. The other bindings stay as they are.

## fixtures

- `ke.kotlinke.android254.core.testing.fixtures.Fixtures`: the sample data object, with the lists and named values below.
- `Fixtures.chapters`: every chapter, in app order.
- `Fixtures.nairobi`: the Nairobi chapter, the default home chapter.
- `Fixtures.mombasa`: the Mombasa chapter.
- `Fixtures.kisumu`: the Kisumu chapter.
- `Fixtures.online`: the online chapter, with no city.
- `Fixtures.topics`: every topic, in app order.
- `Fixtures.compose`: the Jetpack Compose topic.
- `Fixtures.kotlinMultiplatform`: the Kotlin Multiplatform topic.
- `Fixtures.kotlin`: the Kotlin topic.
- `Fixtures.testing`: the testing topic.
- `Fixtures.architecture`: the architecture topic.
- `Fixtures.androidTv`: the Android TV topic.
- `Fixtures.gradle`: the Gradle topic.
- `Fixtures.aiOnDevice`: the AI on device topic.
- `Fixtures.trendingTopics`: topics trending in the Nairobi chapter.
- `Fixtures.members`: every member, with `me` first.
- `Fixtures.me`: the signed-in member, the default session.
- `Fixtures.brian`: a Nairobi member who is looking for work.
- `Fixtures.faith`: a Mombasa member.
- `Fixtures.kevin`: a Kisumu member.
- `Fixtures.zawadi`: an online member.

## session

- `ke.kotlinke.android254.core.testing.session.FakeSession`: the viewer's session, shared by the fakes that have guest rules.
- `FakeSession.state`: the current `AuthState`, as a `StateFlow`.
- `FakeSession.signedInMemberId`: the signed-in member's ID, or null when signed out or a guest.
- `FakeSession.set(state)`: replaces the viewer's `AuthState`.

## fakes

No fakes yet.
