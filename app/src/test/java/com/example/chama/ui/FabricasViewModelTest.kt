package com.example.chama.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.chama.data.AppDatabase
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FabricasViewModelTest {

    private val database: AppDatabase = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rifasViewModelFactory_usaOsDaosDoBanco() {
        ViewModelProvider(ViewModelStore(), rifasViewModelFactory(database))[RifasViewModel::class.java]

        verify(exactly = 1) {
            database.rifaDao()
            database.vendedorDao()
            database.crismandoDao()
            database.colaboradorDao()
        }
    }

    @Test
    fun backupViewModelFactory_usaOBackupDao() {
        ViewModelProvider(ViewModelStore(), backupViewModelFactory(database))[BackupViewModel::class.java]

        verify(exactly = 1) { database.backupDao() }
    }
}
