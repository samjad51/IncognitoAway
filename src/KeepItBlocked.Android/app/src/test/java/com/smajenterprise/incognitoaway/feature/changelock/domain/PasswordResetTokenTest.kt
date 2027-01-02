package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.core.network.UnlockKey
import com.smajenterprise.incognitoaway.feature.changelock.domain.PasswordResetToken.Result
import org.junit.Assert.assertEquals
import org.junit.Test

/** The code was made by the API's PasswordResetCodes.cs with a throwaway key. Fails if the two stop agreeing. */
class PasswordResetTokenTest {
    private val code = "eyJhbGciOiJFUzI1NiIsImtpZCI6InRlc3QiLCJ0eXAiOiJKV1QifQ.eyJhdWQiOiJrZWVwLWl0LWJsb2NrZWQtcGFzc3dvcmQtcmVzZXQiLCJpc3MiOiJodHRwczovL2FwaS5wcm9kLmtlZXBpdGJsb2NrZWQuY29tIiwiZXhwIjoxNzk5MDU1MDAwLCJpYXQiOjE3OTg3OTU4MDAsInBob25lIjoiSzdRTS0yWEhEIn0.UaTkt685aB4swuFGymZn7dYj63ifUstf4djN7bJICwib7hXlFv7pJd6FoaUlghUc3_VmnZY_RMTsJf3eICOmAg"
    private val keys = listOf(UnlockKey.Ec(
        kid = "test",
        x = "E_ArX2qxxkhMoh0268zXBm3yGYI7pdsEEeR2vjFuMig",
        y = "7gRE-F2b3aEKChyFh5nxD0AZInQZdAiZtCf90DBlvfA"
    ))
    private val phoneId = "K7QM-2XHD"
    private val created = 1_798_795_800_000
    private val validFor = 3 * 24 * 60 * 60 * 1000L

    private fun check(token: String = code, phoneId: String = this.phoneId, at: Long = created, keys: List<UnlockKey> = this.keys, issuer: String = ISSUER) =
        PasswordResetToken.check(token, phoneId, at, keys, issuer)

    @Test
    fun acceptsACodeFromTheApiUntilItExpires() {
        assertEquals(Result.VALID, check())
        assertEquals(Result.VALID, check(at = created + validFor - 1000))
        assertEquals(Result.EXPIRED, check(at = created + validFor))
        assertEquals(Result.VALID, check(" " + code.chunked(40).joinToString("\n")))
    }

    @Test
    fun onlyWorksOnItsOwnPhone() {
        assertEquals(Result.WRONG_PHONE, check(phoneId = "K7QM-2XHE"))
        assertEquals(Result.WRONG_PHONE, check(phoneId = ""))
    }

    @Test
    fun rejectsAnythingNotSignedForThis() {
        assertEquals(Result.INVALID, check(keys = emptyList()))
        assertEquals(Result.INVALID, check(issuer = "https://example.com"))
        assertEquals(Result.INVALID, check(code.dropLast(4) + "AAAA"))
        listOf("", "nonsense", "a.b.c").forEach { assertEquals(it, Result.INVALID, check(it)) }
    }

    @Test
    fun isNotAnUnlockCode() {
        assertEquals(PartnerToken.Result.Invalid, PartnerToken.check(code, "a@example.com", created, keys, ISSUER))
    }

    private companion object {
        const val ISSUER = "https://api.prod.keepitblocked.com"
    }
}
