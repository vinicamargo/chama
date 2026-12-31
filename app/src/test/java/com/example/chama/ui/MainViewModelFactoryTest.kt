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
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelFactoryTest {

    private val database: AppDatabase = mockk(relaxed = true)

    @Before
    fun setUp() {
        // Dispatcher que nunca avança: as coroutines do init do VM não chegam a rodar
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `factory cria o MainViewModel com os DAOs do banco`() {
        val provider = ViewModelProvider(ViewModelStore(), mainViewModelFactory(database))

        provider[MainViewModel::class.java]

        verify(exactly = 1) {
            database.crismandoDao()
            database.presencaDao()
            database.vendedorDao()
            database.rifaDao()
            database.colaboradorDao()
            database.presencaColaboradorDao()
            database.backupDao()
        }
    }

    @Test
    fun `mesmo ViewModelStore devolve a mesma instancia, como apos girar a tela`() {
        val store = ViewModelStore()
        val factory = mainViewModelFactory(database)

        val primeira = ViewModelProvider(store, factory)[MainViewModel::class.java]
        // A Activity recriada usa o mesmo store e uma nova factory
        val aposRecriar = ViewModelProvider(store, mainViewModelFactory(database))[MainViewModel::class.java]

        assertSame(primeira, aposRecriar)

        // Ao sair de vez (store limpo), uma nova instância é criada
        store.clear()
        val nova = ViewModelProvider(store, factory)[MainViewModel::class.java]
        assertNotSame(primeira, nova)
    }
}
