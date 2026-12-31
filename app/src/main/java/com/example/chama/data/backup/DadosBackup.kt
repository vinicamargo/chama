package com.example.chama.data.backup

import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.Crismando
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
    val rifas: List<Rifa> = emptyList()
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
        return copy(
            presencas = presencas.filter { it.crismandoId in idsCrismandos },
            presencasColaboradores = presencasColaboradores.filter { it.colaboradorId in idsColaboradores },
            vendedores = vendedoresValidos,
            rifas = rifas.map { r -> if (r.vendedorId != null && r.vendedorId !in idsVendedores) r.copy(vendedorId = null) else r }
        )
    }
}
