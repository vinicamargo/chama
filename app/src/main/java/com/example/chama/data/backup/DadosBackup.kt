package com.example.chama.data.backup

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.Vendedor

/** Retrato completo do banco usado pelo backup: uma lista por tabela, com os ids originais. */
data class DadosBackup(
    val crismandos: List<Crismando> = emptyList(),
    val presencas: List<Presenca> = emptyList(),
    val colaboradores: List<Colaborador> = emptyList(),
    val presencasColaboradores: List<PresencaColaborador> = emptyList(),
    val vendedores: List<Vendedor> = emptyList(),
    val rifas: List<Rifa> = emptyList(),
    val devolucoesBloco: List<DevolucaoBloco> = emptyList()
) {
    /**
     * Remove referências quebradas (ex: arquivo editado à mão) para a restauração
     * não falhar nas chaves estrangeiras.
     */
    fun consistente(): DadosBackup {
        val idsCrismandos = crismandos.map { it.crismandoId }.toSet()
        val idsColaboradores = colaboradores.map { it.colaboradorId }.toSet()
        val vendedoresValidos = vendedores.filter { v -> v.colaboradorId == null || v.colaboradorId in idsColaboradores }
        val idsVendedores = vendedoresValidos.map { it.vendedorId }.toSet()
        val rifasValidas = rifas.map { r -> if (r.vendedorId != null && r.vendedorId !in idsVendedores) r.copy(vendedorId = null) else r }
        val donoDoBloco = rifasValidas.filter { it.vendedorId != null }.associate { it.bloco to it.vendedorId }
        return copy(
            presencas = presencas.filter { it.crismandoId in idsCrismandos },
            presencasColaboradores = presencasColaboradores.filter { it.colaboradorId in idsColaboradores },
            vendedores = vendedoresValidos,
            rifas = rifasValidas,
            // Devolução só vale para o dono atual do bloco
            devolucoesBloco = devolucoesBloco.filter { donoDoBloco[it.bloco] == it.vendedorId }
        )
    }
}
