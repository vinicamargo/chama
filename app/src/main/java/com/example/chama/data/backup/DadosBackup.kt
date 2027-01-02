package com.example.chama.data.backup

import com.example.chama.data.entity.Caixa
import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Colaborador
import com.example.chama.data.entity.ContaFinanceira
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.DevolucaoBloco
import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.Externo
import com.example.chama.data.entity.Inscricao
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.PresencaColaborador
import com.example.chama.data.entity.Rifa
import com.example.chama.data.entity.TipoParticipante
import com.example.chama.data.entity.Vendedor

/** Retrato completo do banco usado pelo backup: uma lista por tabela, com os ids originais. */
data class DadosBackup(
    val crismandos: List<Crismando> = emptyList(),
    val presencas: List<Presenca> = emptyList(),
    val colaboradores: List<Colaborador> = emptyList(),
    val presencasColaboradores: List<PresencaColaborador> = emptyList(),
    val vendedores: List<Vendedor> = emptyList(),
    val rifas: List<Rifa> = emptyList(),
    val devolucoesBloco: List<DevolucaoBloco> = emptyList(),
    /** Nulo quando a origem não tem financeiro (backup anterior à v16, planilha): a restauração mantém o atual. */
    val financeiro: DadosFinanceiros? = null,
    /** Nulo quando a origem não tem eventos (backup anterior à v18, planilha): a restauração mantém os atuais. */
    val eventos: DadosEventos? = null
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
        val financeiroValido = financeiro?.consistente()
        // Sem financeiro na origem não dá para conferir o caixa do evento: a restauração confere com os atuais
        val eventosValidos = eventos?.consistente(
            idsCrismandos = idsCrismandos,
            idsColaboradores = idsColaboradores,
            idsCaixas = financeiroValido?.caixas?.map { it.caixaId }?.toSet()
        )
        val idsInscricoes = eventosValidos?.inscricoes?.map { it.inscricaoId }?.toSet().orEmpty()
        return copy(
            presencas = presencas.filter { it.crismandoId in idsCrismandos },
            presencasColaboradores = presencasColaboradores.filter { it.colaboradorId in idsColaboradores },
            vendedores = vendedoresValidos,
            rifas = rifasValidas,
            // Devolução só vale para o dono atual do bloco
            devolucoesBloco = devolucoesBloco.filter { donoDoBloco[it.bloco] == it.vendedorId },
            // Lançamento só aponta para inscrição que veio no mesmo backup
            financeiro = financeiroValido?.copy(
                movimentacoes = financeiroValido.movimentacoes.map { m ->
                    m.copy(inscricaoId = m.inscricaoId?.takeIf { it in idsInscricoes })
                }
            ),
            eventos = eventosValidos
        )
    }
}

data class DadosFinanceiros(
    val contas: List<ContaFinanceira> = emptyList(),
    val caixas: List<Caixa> = emptyList(),
    val categorias: List<CategoriaFinanceira> = emptyList(),
    val movimentacoes: List<Movimentacao> = emptyList()
) {
    /** Remove referências quebradas; movimentação sem conta não tem onde ficar e é descartada. */
    fun consistente(): DadosFinanceiros {
        val idsContas = contas.map { it.contaId }.toSet()
        val idsCaixas = caixas.map { it.caixaId }.toSet()
        // Categoria é de um caixa: sem o caixa, ela some (e os lançamentos ficam sem categoria)
        val categoriasValidas = categorias.filter { it.caixaId in idsCaixas }
        val idsCategorias = categoriasValidas.map { it.categoriaId }.toSet()
        return copy(
            categorias = categoriasValidas,
            movimentacoes = movimentacoes.filter { it.contaId in idsContas }.map { m ->
                m.copy(
                    caixaId = m.caixaId?.takeIf { it in idsCaixas },
                    categoriaId = m.categoriaId?.takeIf { it in idsCategorias }
                )
            }
        )
    }
}

data class DadosEventos(
    val eventos: List<Evento> = emptyList(),
    val externos: List<Externo> = emptyList(),
    val inscricoes: List<Inscricao> = emptyList()
) {
    /**
     * Descarta inscrições sem evento ou sem pessoa (e repetidas) e desliga o evento de um caixa
     * que não existe. [idsCaixas] nulo: caixas desconhecidos, o vínculo é mantido.
     */
    fun consistente(idsCrismandos: Set<Long>, idsColaboradores: Set<Long>, idsCaixas: Set<Long>?): DadosEventos {
        val idsEventos = eventos.map { it.eventoId }.toSet()
        val idsExternos = externos.map { it.externoId }.toSet()
        val inscricoesValidas = inscricoes
            .filter { i ->
                i.eventoId in idsEventos && when (i.tipo) {
                    TipoParticipante.CRISMANDO -> i.crismandoId in idsCrismandos
                    TipoParticipante.COLABORADOR -> i.colaboradorId in idsColaboradores
                    TipoParticipante.EXTERNO -> i.externoId in idsExternos
                }
            }
            // Só o id do tipo fica preenchido
            .map { i ->
                i.copy(
                    crismandoId = i.crismandoId.takeIf { i.tipo == TipoParticipante.CRISMANDO },
                    colaboradorId = i.colaboradorId.takeIf { i.tipo == TipoParticipante.COLABORADOR },
                    externoId = i.externoId.takeIf { i.tipo == TipoParticipante.EXTERNO }
                )
            }
            .distinctBy { Triple(it.eventoId, it.tipo, it.pessoaId) }
        return copy(
            eventos = if (idsCaixas == null) eventos else eventos.map { e -> e.copy(caixaId = e.caixaId?.takeIf { it in idsCaixas }) },
            inscricoes = inscricoesValidas
        )
    }
}

/**
 * Inscrições atuais que sobrevivem a uma restauração sem eventos. Crismandos e colaboradores são
 * apagados e regravados, e um backup antigo pode dar o mesmo id a outra pessoa: a inscrição só
 * fica quando o id continua com o mesmo nome. Externos não são tocados.
 */
fun inscricoesPreservadas(
    inscricoes: List<Inscricao>,
    antes: DadosBackup,
    depois: DadosBackup
): List<Inscricao> {
    fun chave(nome: String) = nome.trim().lowercase()
    val crismandosAntes = antes.crismandos.associate { it.crismandoId to chave(it.nome) }
    val crismandosDepois = depois.crismandos.associate { it.crismandoId to chave(it.nome) }
    val colaboradoresAntes = antes.colaboradores.associate { it.colaboradorId to chave(it.nome) }
    val colaboradoresDepois = depois.colaboradores.associate { it.colaboradorId to chave(it.nome) }
    fun mesmaPessoa(id: Long?, antigos: Map<Long, String>, novos: Map<Long, String>) =
        id != null && novos[id] != null && novos[id] == antigos[id]

    return inscricoes.filter { i ->
        when (i.tipo) {
            TipoParticipante.CRISMANDO -> mesmaPessoa(i.crismandoId, crismandosAntes, crismandosDepois)
            TipoParticipante.COLABORADOR -> mesmaPessoa(i.colaboradorId, colaboradoresAntes, colaboradoresDepois)
            TipoParticipante.EXTERNO -> true
        }
    }
}
