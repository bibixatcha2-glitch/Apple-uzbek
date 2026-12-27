package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.auth.configuredFirebaseAuth
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `firebase auth is optional when no firebase app is configured`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(FirebaseApp.getApps(context).isEmpty())
    assertTrue(configuredFirebaseAuth(context) == null)
  }
}
