insert into public.chapters (id, name, city, kind) values
  ('chp_nairobi', 'Nairobi', 'Nairobi', 'CITY'),
  ('chp_mombasa', 'Mombasa', 'Mombasa', 'CITY'),
  ('chp_kisumu', 'Kisumu', 'Kisumu', 'CITY'),
  ('chp_kampala', 'Kampala', 'Kampala', 'CITY'),
  ('chp_online', 'Online', null, 'ONLINE')
on conflict (id) do update
  set name = excluded.name, city = excluded.city, kind = excluded.kind;

insert into public.topics (id, name, category, description) values
  ('top_compose', 'Jetpack Compose', 'STACK', 'Declarative UI for Android'),
  ('top_kotlin', 'Kotlin 2.0+', 'STACK', 'The K2 compiler and new language features'),
  ('top_coroutines', 'Coroutines & Flow', 'STACK', 'Async work and reactive streams'),
  ('top_kmp', 'Kotlin Multiplatform', 'STACK', 'Share code across Android, iOS and web'),
  ('top_cmp', 'Compose Multiplatform', 'STACK', 'Compose UI beyond Android'),
  ('top_architecture', 'Modern architecture', 'ARCHITECTURE', null),
  ('top_room_sqldelight', 'Room & SQLDelight', 'ARCHITECTURE', null),
  ('top_ktor', 'Ktor & networking', 'ARCHITECTURE', null),
  ('top_testing', 'Testing & CI/CD', 'ARCHITECTURE', null),
  ('top_di', 'Dependency injection', 'ARCHITECTURE', null),
  ('top_ai_on_device', 'AI & Gemini Nano', 'EMERGING', null),
  ('top_performance', 'Performance & benchmarks', 'EMERGING', null),
  ('top_gradle', 'Gradle builds', 'EMERGING', null),
  ('top_wear_foldables', 'Wear OS & foldables', 'EMERGING', null),
  ('top_android_tv', 'Android TV', null, null)
on conflict (id) do update
  set name = excluded.name, category = excluded.category, description = excluded.description;
