package com.example.chama.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chama.data.AppDatabase
import com.example.chama.data.backup.BackupNormalizado
import com.example.chama.data.backup.ResumoBackup
import com.example.chama.data.backup.ServicoBackup
import com.example.chama.data.backup.lerBackupLegado
import com.example.chama.data.dao.BackupDao
import com.example.chama.utils.ZipBackupUtils
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Exportação e restauração do backup, na tela de Configurações. */
class BackupViewModel(
    private val backupDao: BackupDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    /**
     * Resumo do backup escolhido para a confirmação (data e contagens do manifest.json).
     * Null se não der para ler o arquivo: a tela mostra só o aviso de substituição.
     */
    suspend fun resumoDoBackup(context: Context, uri: Uri): String? = withContext(ioDispatcher) {
        runCatching {
            val manifest = ZipBackupUtils.lerTextoDoZip(context, uri, BackupNormalizado.MANIFEST)
            if (manifest == null) ResumoBackup.FORMATO_ANTIGO
            else ResumoBackup.doManifest(BackupNormalizado.lerManifest(manifest))
        }.getOrNull()
    }

    /**
     * Restaura um backup .zip, substituindo os dados atuais.
     * Formato novo (com manifest.json): um CSV por tabela, restaurado numa transação única.
     * Sem manifest: backups antigos (dados.csv + vendedores.csv).
     */
    fun importarBackupZip(
        context: Context,
        uri: Uri,
        onConcluido: (sucesso: Boolean, mensagem: String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch(ioDispatcher) {
            val resultado = runCatching {
                val conteudo = ZipBackupUtils.lerZip(context, uri)
                if (BackupNormalizado.MANIFEST in conteudo.textos) {
                    // Lê e valida tudo antes de apagar qualquer coisa
                    val dados = BackupNormalizado.lerArquivos(conteudo.textos, conteudo.fotos)
                    backupDao.substituirTudo(dados)
                    "Backup restaurado: ${dados.crismandos.size} crismandos e ${dados.colaboradores.size} colaboradores"
                } else {
                    // Mesmo caminho do formato novo: apaga e regrava tudo numa transação única
                    val dados = lerBackupLegado(conteudo.textos, conteudo.fotos, atual = backupDao.lerTudo())
                    backupDao.substituirTudo(dados.consistente())
                    "Backup antigo restaurado: ${dados.crismandos.size} crismandos"
                }
            }
            resultado.exceptionOrNull()?.printStackTrace()
            val mensagem = resultado.getOrElse { e ->
                (e as? BackupNormalizado.BackupInvalidoException)?.message ?: "Não foi possível importar o backup"
            }
            withContext(Dispatchers.Main) { onConcluido(resultado.isSuccess, mensagem) }
        }
    }

    /** Backup completo no formato normalizado (um CSV por tabela + manifest.json + fotos). */
    suspend fun exportarBackupCompletoZip(context: Context): File = withContext(ioDispatcher) {
        ServicoBackup.gerarZip(context, backupDao)
    }
}

fun backupViewModelFactory(database: AppDatabase): ViewModelProvider.Factory = viewModelFactory {
    initializer { BackupViewModel(database.backupDao()) }
}
