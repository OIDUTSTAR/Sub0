package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.OfficialBrandCatalog
import com.example.data.repository.ServiceCatalogRepository
import com.example.util.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SUB0", appName)
    }

    @Test
    fun `launch critical resources and notification channel are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val siteKey = context.getString(R.string.recaptcha_site_key)
        assertTrue(siteKey.isNotBlank())

        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue(dbId.isNotBlank())

        val smallIcon = ContextCompat.getDrawable(context, R.drawable.ic_notification_sub0)
        assertNotNull(smallIcon)

        NotificationHelper.ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(manager.getNotificationChannel(NotificationHelper.CHANNEL_ID))
    }

    @Test
    fun `main activity launches and service catalog falls back cleanly without firestore`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())

        val services = runBlocking { ServiceCatalogRepository(db = null).observeServices().first() }
        assertEquals(OfficialBrandCatalog.services.size, services.size)
    }
}
