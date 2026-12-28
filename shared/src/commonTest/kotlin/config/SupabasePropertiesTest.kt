package ke.kotlinke.android254.config

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SupabasePropertiesTest {
    @Test
    fun `both keys give a config`() {
        val text = "supabase.url=https://abc.supabase.co\nsupabase.publishableKey=sb_publishable_x\n"

        assertEquals(SupabaseConfig("https://abc.supabase.co", "sb_publishable_x"), SupabaseProperties.parse(text))
    }

    @Test
    fun `values are trimmed and comments and other lines are ignored`() {
        val text = "# local\nother=x\n  supabase.url =  https://abc.supabase.co  \nsupabase.publishableKey= key \n"

        assertEquals(SupabaseConfig("https://abc.supabase.co", "key"), SupabaseProperties.parse(text))
    }

    @Test
    fun `a missing file or key or value gives null`() {
        assertNull(SupabaseProperties.parse(null))
        assertNull(SupabaseProperties.parse(""))
        assertNull(SupabaseProperties.parse("supabase.url=https://abc.supabase.co"))
        assertNull(SupabaseProperties.parse("supabase.publishableKey=key"))
        assertNull(SupabaseProperties.parse("supabase.url=\nsupabase.publishableKey=key"))
    }
}
