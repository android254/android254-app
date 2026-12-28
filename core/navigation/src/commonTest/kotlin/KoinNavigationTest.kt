package ke.kotlinke.android254.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@Serializable private data object FirstKey : NavKey

@Serializable private data object SecondKey : NavKey

@Serializable private data class ThirdKey(
    val label: String,
) : NavKey

@Serializable private data object TestListKey : ListPaneKey

@Serializable private data object TestDetailKey : DetailPaneKey

@Serializable private data object TestMainKey : MainPaneKey

@Serializable private data object TestSupportingKey : SupportingPaneKey

@Serializable private data object TestSheetKey : SheetKey

class KoinNavigationTest {
    @Test
    fun `declarations from two modules both install an entry for their key`() {
        val first = module { navigation<FirstKey> {} }
        val second = module { navigation<SecondKey> {} }
        val koin = koinApplication { modules(first, second) }.koin

        assertEquals(2, koin.getAll<EntryInstaller>().size)
        val provider = koin.navigationEntryProvider()
        assertNotEquals(provider(FirstKey).contentKey, provider(SecondKey).contentKey)
    }

    @Test
    fun `key registrations from two modules round trip through the saved state configuration`() {
        val first =
            module {
                navKeys(
                    "first",
                    NavKeyRegistration { subclass(FirstKey::class, FirstKey.serializer()) },
                )
            }
        val second =
            module {
                navKeys(
                    "second",
                    NavKeyRegistration { subclass(ThirdKey::class, ThirdKey.serializer()) },
                )
            }
        val koin = koinApplication { modules(first, second) }.koin
        val configuration = koin.navigationSavedStateConfiguration()
        val json = Json { serializersModule = configuration.serializersModule }
        val serializer = PolymorphicSerializer(NavKey::class)

        listOf<NavKey>(FirstKey, ThirdKey("second")).forEach { key ->
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded))
        }
    }

    @Test
    fun `each marked entry gets its marker's scene metadata and a plain key gets none`() {
        val declared =
            module {
                navigation<TestListKey> {}
                navigation<TestDetailKey> {}
                navigation<TestMainKey> {}
                navigation<TestSupportingKey> {}
                navigation<TestSheetKey> {}
                navigation<FirstKey> {}
            }
        val provider = koinApplication { modules(declared) }.koin.navigationEntryProvider()

        assertEquals(SceneMetadata.listPane, provider(TestListKey).metadata)
        assertEquals(SceneMetadata.detailPane, provider(TestDetailKey).metadata)
        assertEquals(SceneMetadata.mainPane, provider(TestMainKey).metadata)
        assertEquals(SceneMetadata.supportingPane, provider(TestSupportingKey).metadata)
        assertEquals(SceneMetadata.sheet, provider(TestSheetKey).metadata)
        assertEquals(emptyMap(), provider(FirstKey).metadata)
    }
}
