package com.indidevs.virtumic.data.repository

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DefaultSettingsRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: DefaultSettingsRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("virtumic_settings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        repository = DefaultSettingsRepository(context)
    }

    @Test
    fun `soundboard uris are persisted in order without duplicates`() {
        val first = Uri.parse("content://test.provider/audio/first.mp3")
        val second = Uri.parse("content://test.provider/audio/second.mp3")

        repository.setSoundboardUris(listOf(first, second, first))

        assertEquals(listOf(first, second), repository.getSoundboardUris())
    }
}
