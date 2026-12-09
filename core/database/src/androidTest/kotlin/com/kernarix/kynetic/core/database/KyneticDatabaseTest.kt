package com.kernarix.kynetic.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KyneticDatabaseTest {

    private lateinit var database: KyneticDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, KyneticDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun upsertAndObserveCatalogueMetadata() = runTest {
        val dao = database.catalogueMetadataDao()
        val metadata = CatalogueMetadataEntity(
            catalogueVersion = "1.0.0",
            checksum = "abc123",
            exerciseCount = 25,
            muscleCount = 42,
            lastSeededEpochMillis = 1_700_000_000_000L
        )
        dao.upsert(metadata)

        val observed = dao.observeMetadata().first()
        assertEquals("1.0.0", observed?.catalogueVersion)
        assertEquals(25, observed?.exerciseCount)
    }
}
