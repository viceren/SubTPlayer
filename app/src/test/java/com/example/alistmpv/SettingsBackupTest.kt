package com.example.alistmpv

import com.example.alistmpv.prefs.SettingsBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    @Test
    fun encodeDecodeRoundTripAllTypes() {
        val entries = listOf(
            SettingsBackup.Entry("a_bool", SettingsBackup.Value.Bool(true)),
            SettingsBackup.Entry("b_int", SettingsBackup.Value.IntVal(42)),
            SettingsBackup.Entry("c_long", SettingsBackup.Value.LongVal(123456789012L)),
            SettingsBackup.Entry("d_float", SettingsBackup.Value.FloatVal(1.5f)),
            SettingsBackup.Entry("e_double", SettingsBackup.Value.DoubleVal(2.25)),
            SettingsBackup.Entry("f_str", SettingsBackup.Value.Str("中文设置")),
            SettingsBackup.Entry("g_set", SettingsBackup.Value.StrSet(setOf("b", "a")))
        )
        val json = SettingsBackup.encode(entries)
        val decoded = SettingsBackup.decode(json)
        assertEquals(entries.size, decoded.size)
        val map = decoded.associate { it.key to it.value }
        assertEquals(SettingsBackup.Value.Bool(true), map["a_bool"])
        assertEquals(SettingsBackup.Value.IntVal(42), map["b_int"])
        assertEquals(SettingsBackup.Value.LongVal(123456789012L), map["c_long"])
        assertEquals(SettingsBackup.Value.FloatVal(1.5f), map["d_float"])
        assertEquals(SettingsBackup.Value.DoubleVal(2.25), map["e_double"])
        assertEquals(SettingsBackup.Value.Str("中文设置"), map["f_str"])
        assertEquals(SettingsBackup.Value.StrSet(setOf("a", "b")), map["g_set"])
    }

    @Test
    fun decodeRejectsUnsupportedVersionOrType() {
        assertThrows(IllegalArgumentException::class.java) {
            SettingsBackup.decode("""{"version":99,"settings":{}}""")
        }
        val e = assertThrows(IllegalStateException::class.java) {
            SettingsBackup.decode("""{"version":1,"settings":{"k":{"type":"weird","value":1}}}""")
        }
        assertTrue(e.message.orEmpty().contains("weird"))
    }
}
