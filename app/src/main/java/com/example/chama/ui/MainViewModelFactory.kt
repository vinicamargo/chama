package com.example.chama.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chama.data.AppDatabase

/**
 * Fábrica do [MainViewModel] usada com `by viewModels { ... }` na MainActivity.
 *
 * Assim a instância fica guardada no ViewModelStore e sobrevive à recriação da Activity
 * (girar a tela, trocar tema etc.), e o `onCleared()` é chamado quando ela sai de vez.
 */
fun mainViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        MainViewModel(
            database.crismandoDao(),
            database.presencaDao(),
            database.vendedorDao(),
            database.rifaDao(),
            database.colaboradorDao(),
            database.presencaColaboradorDao(),
            database.backupDao()
        )
    }
}
