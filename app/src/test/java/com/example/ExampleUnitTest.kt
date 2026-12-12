package com.example

import com.example.data.repository.OfficialBrandCatalog
import com.example.data.repository.ServiceCatalogRepository
import com.example.util.FirebaseGuard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests executing on the host JVM.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun firebaseGuard_returnsNullWithoutThrowingWhenUninitialized() {
    assertFalse(FirebaseGuard.isAvailable())
    assertNull(FirebaseGuard.authOrNull())
    assertNull(FirebaseGuard.currentUserOrNull())
    assertNull(FirebaseGuard.projectIdOrNull())
  }

  @Test
  fun serviceCatalogRepository_emitsBuiltInCatalogWhenFirestoreIsNull() = runBlocking {
    val services = ServiceCatalogRepository(db = null).observeServices().first()
    assertEquals(OfficialBrandCatalog.services.size, services.size)
  }
}
