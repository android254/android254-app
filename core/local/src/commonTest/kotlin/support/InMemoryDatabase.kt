package ke.kotlinke.android254.core.local.support

import ke.kotlinke.android254.core.local.database.Android254Database

/** Returns a fresh, empty in-memory [Android254Database] for a single test. Close it when the test ends. */
expect fun inMemoryDatabase(): Android254Database
