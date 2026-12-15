package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.core.ai.ZiyaServiceLocator
import com.example.core.privacy.ZiyaPreferencesRepository
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.Shadows

object TestIsolationHelper {

    fun resetBeforeTest(context: Context = ApplicationProvider.getApplicationContext<Application>()) {
        ZiyaServiceLocator.resetForTests()
        clearAppStorage(context)
        val repo = ZiyaServiceLocator.repository(context)
        runBlocking {
            repo.resetAllForTests()
        }
        ZiyaServiceLocator.resetForTests()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    fun cleanupAfterTest(context: Context = ApplicationProvider.getApplicationContext<Application>()) {
        runCatching {
            val repo = ZiyaPreferencesRepository(context)
            runBlocking { repo.resetAllForTests() }
        }
        ZiyaServiceLocator.resetForTests()
        clearAppStorage(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    fun clearViewModel(viewModel: ViewModel) {
        val store = ViewModelStore()
        val method = ViewModelStore::class.java.getDeclaredMethod("put", String::class.java, ViewModel::class.java)
        method.isAccessible = true
        method.invoke(store, "test_vm_${System.identityHashCode(viewModel)}", viewModel)
        store.clear()
    }

    suspend fun awaitCondition(
        timeoutMs: Long = 5_000L,
        failureMessage: String = "Condition was not satisfied within ${timeoutMs}ms",
        predicate: suspend () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            yield()
            if (predicate()) return
            delay(15L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        yield()
        if (!predicate()) {
            throw AssertionError(failureMessage)
        }
    }

    private fun clearAppStorage(context: Context) {
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        prefsDir.listFiles()?.forEach { file ->
            val prefName = file.nameWithoutExtension
            runCatching {
                context.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().commit()
            }
            runCatching { file.delete() }
        }
        runCatching { File(context.filesDir, "ziya_chat_history.json").delete() }
        runCatching { File(context.filesDir, "ziya_favorite_stories.json").delete() }
        runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
    }
}

class ZiyaTestIsolationRule : TestWatcher() {
    override fun starting(description: Description) {
        TestIsolationHelper.resetBeforeTest()
    }

    override fun finished(description: Description) {
        TestIsolationHelper.cleanupAfterTest()
    }
}
