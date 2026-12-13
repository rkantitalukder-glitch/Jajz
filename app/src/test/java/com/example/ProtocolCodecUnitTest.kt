package com.example

import com.example.data.remote.GitHubRemoteDataSource
import com.example.domain.DEFAULT_USERKEY_URL
import com.example.domain.GitHubUrlParser
import com.example.domain.LicenseDuration
import com.example.domain.ParsedLicenseLine
import com.example.domain.UpdatePayload
import com.example.domain.UserkeyCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolCodecUnitTest {

    @Test
    fun `parses default github userkey url correctly`() {
        val target = GitHubUrlParser.parse(DEFAULT_USERKEY_URL)
        assertNotNull(target)
        assertEquals("rkantitalukder-glitch", target?.owner)
        assertEquals("-ojantha-nexus-license", target?.repo)
        assertEquals("main", target?.branch)
        assertEquals("Userkey.txt", target?.filePath)
    }

    @Test
    fun `parses raw githubusercontent url and nested update path`() {
        val rawUrl = "https://raw.githubusercontent.com/myorg/my-repo/release/keys/Userkey.txt"
        val target = GitHubUrlParser.parse(rawUrl)
        assertNotNull(target)
        assertEquals("myorg", target?.owner)
        assertEquals("my-repo", target?.repo)
        assertEquals("release", target?.branch)
        assertEquals("keys/Userkey.txt", target?.filePath)

        val updateTarget = GitHubUrlParser.resolveUpdateTarget(rawUrl, "/Update.json")
        assertEquals("Update.json", updateTarget?.filePath)
        assertEquals("release", updateTarget?.branch)
    }

    @Test
    fun `parses lifetime and timed userkey lines and cleans invalid lines`() {
        val input = """
            
            # comment line
            nx-45d1-0a68-ba57-b66c
            NX-8B9E-5FF0-E541-997E|1797200000000
            NX-LIFE-0001-0002|LIFETIME
            bad line with spaces
            NX-BAD-EXPIRY|not_a_number
            
        """.trimIndent()

        val parsed = UserkeyCodec.parse(input)
        assertEquals(3, parsed.size)
        assertEquals(ParsedLicenseLine("NX-45D1-0A68-BA57-B66C", null), parsed[0])
        assertEquals(ParsedLicenseLine("NX-8B9E-5FF0-E541-997E", 1797200000000L), parsed[1])
        assertEquals(ParsedLicenseLine("NX-LIFE-0001-0002", null), parsed[2])

        val serialized = UserkeyCodec.serialize(parsed)
        val expected = "NX-45D1-0A68-BA57-B66C\nNX-8B9E-5FF0-E541-997E|1797200000000\nNX-LIFE-0001-0002\n"
        assertEquals(expected, serialized)
    }

    @Test
    fun `computes exact duration offsets and formats remaining time`() {
        val base = 1_700_000_000_000L
        assertEquals(base + 20L * 60L * 1000L, UserkeyCodec.computeExpiryEpochMs(LicenseDuration.MIN_20, base))
        assertEquals(base + 2L * 86_400_000L, UserkeyCodec.computeExpiryEpochMs(LicenseDuration.DAYS_2, base))
        assertEquals(base + 5L * 86_400_000L, UserkeyCodec.computeExpiryEpochMs(LicenseDuration.DAYS_5, base))
        assertEquals(base + 30L * 86_400_000L, UserkeyCodec.computeExpiryEpochMs(LicenseDuration.DAYS_30, base))
        assertNull(UserkeyCodec.computeExpiryEpochMs(LicenseDuration.LIFETIME, base))

        assertEquals("Lifetime", UserkeyCodec.formatRemainingTime(null, base))
        assertEquals("EXPIRED", UserkeyCodec.formatRemainingTime(base - 1, base))
        assertEquals("19m left", UserkeyCodec.formatRemainingTime(base + 19L * 60_000L + 30_000L, base))
    }

    @Test
    fun `serializes and parses UpdatePayload matching exact schema`() {
        val remote = GitHubRemoteDataSource()
        val payload = UpdatePayload(
            updateEnabled = true,
            version = "2.1",
            title = "Update Required",
            message = "A mandatory update is available.",
            telegramChannelUrl = "https://t.me/rsmarketin",
            forceJoinTelegram = true,
            updatedAt = "2026-12-13T00:00:00Z"
        )
        val json = remote.serializeUpdateJson(payload)
        assertTrue(json.contains("\"updateEnabled\": true"))
        assertTrue(json.contains("\"telegramChannelUrl\": \"https://t.me/rsmarketin\""))
        assertTrue(json.contains("\"forceJoinTelegram\": true"))

        val parsed = remote.parseUpdateJson(json, "https://t.me/rsmarketin")
        assertEquals(payload, parsed)
    }
}
