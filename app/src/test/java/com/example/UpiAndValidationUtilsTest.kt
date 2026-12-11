package com.example

import com.example.data.repository.OfficialBrandCatalog
import com.example.data.repository.ServiceCatalogRepository
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Subscription
import com.example.ui.auth.CustomTokenAuthHelper
import com.example.ui.auth.EmailLinkAuthHelper
import com.example.ui.auth.OAuthProviderType
import com.example.ui.auth.PhoneAuthHelper
import com.example.util.UpiIntentHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiAndValidationUtilsTest {

    @Test
    fun `isValidUpiId accepts standard handles and rejects invalid strings`() {
        assertTrue(UpiIntentHelper.isValidUpiId("netflix@okaxis"))
        assertTrue(UpiIntentHelper.isValidUpiId("merchant.pay@upi"))
        assertFalse(UpiIntentHelper.isValidUpiId(""))
        assertFalse(UpiIntentHelper.isValidUpiId("notanupiid"))
        assertFalse(UpiIntentHelper.isValidUpiId("@upi"))
        assertFalse(UpiIntentHelper.isValidUpiId("user@"))
        assertFalse(UpiIntentHelper.isValidUpiId("user name@upi"))
    }

    @Test
    fun `canLaunchUpiPayment enforces INR currency, positive price, and valid UPI ID`() {
        val valid = Subscription(name = "Spotify", price = 119.0, currency = CurrencyCode.INR.name, upiId = "spotify@icici")
        assertTrue(UpiIntentHelper.canLaunchUpiPayment(valid).first)

        val usdSub = valid.copy(currency = CurrencyCode.USD.name)
        assertFalse(UpiIntentHelper.canLaunchUpiPayment(usdSub).first)

        val zeroSub = valid.copy(price = 0.0)
        assertFalse(UpiIntentHelper.canLaunchUpiPayment(zeroSub).first)

        val badUpiSub = valid.copy(upiId = "invalid")
        assertFalse(UpiIntentHelper.canLaunchUpiPayment(badUpiSub).first)
    }

    @Test
    fun `phone number normalization converts 10-digit Indian numbers to E164`() {
        assertEquals("+919876543210", PhoneAuthHelper.normalizePhoneNumber("9876543210"))
        assertEquals("+919876543210", PhoneAuthHelper.normalizePhoneNumber("+91 98765-43210"))
        assertEquals("+14155552671", PhoneAuthHelper.normalizePhoneNumber("+1 (415) 555-2671"))

        assertTrue(PhoneAuthHelper.isValidE164("+919876543210"))
        assertFalse(PhoneAuthHelper.isValidE164("9876543210"))
        assertFalse(PhoneAuthHelper.isValidE164("+0123456789"))
    }

    @Test
    fun `normalizeDomain cleans protocols and appends com when missing`() {
        assertEquals("netflix.com", ServiceCatalogRepository.normalizeDomain("https://www.netflix.com/browse"))
        assertEquals("linear.app", ServiceCatalogRepository.normalizeDomain("linear.app"))
        assertEquals("spotify.com", ServiceCatalogRepository.normalizeDomain("Spotify"))
        assertEquals("", ServiceCatalogRepository.normalizeDomain("   "))
    }

    @Test
    fun `every official catalog service resolves to a unique bundled brand drawable`() {
        assertTrue(OfficialBrandCatalog.services.size >= 36)
        val resolvedDrawables = OfficialBrandCatalog.services.map { service ->
            val byId = OfficialBrandCatalog.brandDrawableFor(logoKey = service.id)
            assertNotNull("Missing drawable for id=${service.id}", byId)

            val byNameAndDomain = OfficialBrandCatalog.brandDrawableFor(
                name = service.name,
                domain = service.domain
            )
            assertEquals("Drawable mismatch for ${service.name}", byId, byNameAndDomain)
            byId!!
        }
        assertEquals(OfficialBrandCatalog.services.size, resolvedDrawables.toSet().size)
        assertNull(OfficialBrandCatalog.brandDrawableFor(name = "Custom Local Gym", domain = "localgym.in"))
    }

    @Test
    fun `isPlausibleJwtFormat validates 3-part base64url tokens`() {
        assertTrue(CustomTokenAuthHelper.isPlausibleJwtFormat("eyJhbGciOiJSUzI1NiJ9.eyJ1aWQiOiIxMjMifQ.c2lnbmF0dXJlMTIz"))
        assertFalse(CustomTokenAuthHelper.isPlausibleJwtFormat(""))
        assertFalse(CustomTokenAuthHelper.isPlausibleJwtFormat("only.two"))
        assertFalse(CustomTokenAuthHelper.isPlausibleJwtFormat("has spaces.in.tokenvalue1234567890"))
    }

    @Test
    fun `email link helper validates email addresses and https auth links`() {
        assertTrue(EmailLinkAuthHelper.isValidEmail("alex.dev@example.com"))
        assertFalse(EmailLinkAuthHelper.isValidEmail("invalid-email"))
        assertFalse(EmailLinkAuthHelper.isValidEmail("user@domain"))

        assertTrue(
            EmailLinkAuthHelper.isPlausibleAuthLink(
                "https://gen-lang-client-0289523074.firebaseapp.com/__/auth/action?mode=signIn&oobCode=abc123"
            )
        )
        assertFalse(EmailLinkAuthHelper.isPlausibleAuthLink("http://insecure.example.com/__/auth/action?oobCode=123"))
        assertFalse(EmailLinkAuthHelper.isPlausibleAuthLink("https://example.com/no-auth-params"))
    }

    @Test
    fun `oauth provider catalog includes Apple GitHub Microsoft X and Yahoo`() {
        val providerIds = OAuthProviderType.entries.map { it.providerId }.toSet()
        assertTrue("apple.com" in providerIds)
        assertTrue("github.com" in providerIds)
        assertTrue("microsoft.com" in providerIds)
        assertTrue("twitter.com" in providerIds)
        assertTrue("yahoo.com" in providerIds)
    }
}
