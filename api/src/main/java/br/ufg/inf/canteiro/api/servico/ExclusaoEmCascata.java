package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.AlocacaoMapper;
import br.ufg.inf.canteiro.api.mapper.AlvaraMapper;
import br.ufg.inf.canteiro.api.mapper.ConsumoMapper;
import br.ufg.inf.canteiro.api.mapper.EtapaMapper;
import br.ufg.inf.canteiro.api.mapper.ObraMapper;
import br.ufg.inf.canteiro.api.mapper.OcorrenciaMapper;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.api.repositorio.OcorrenciaRepositorio;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Exclusão lógica em cascata (modelo de domínio, seção 4), compartilhada pelos serviços de obra e de etapa.
 *
 * <ul>
 *   <li>Obra → alvará, etapas (com suas ocorrências e consumos) e alocações;</li>
 *   <li>Etapa → ocorrências e consumos.</li>
 * </ul>
 *
 * <p>Cada registro excluído gera o seu próprio evento {@code DELETE} (filhos antes do pai). O MongoDB standalone
 * não tem transação entre documentos; se uma gravação falhar no meio, os registros já marcados continuam
 * excluídos e a operação pode ser repetida (ela só atua sobre os ainda ativos).</p>
 */
@Component
public class ExclusaoEmCascata {

    private final ObraRepositorio obras;
    private final EtapaRepositorio etapas;
    private final OcorrenciaRepositorio ocorrencias;
    private final ConsumoRepositorio consumos;
    private final AlocacaoRepositorio alocacoes;
    private final PublicadorEventos publicador;

    /**
     * Cria o componente.
     *
     * @param obras       repositório de obras
     * @param etapas      repositório de etapas
     * @param ocorrencias repositório de ocorrências
     * @param consumos    repositório de consumos
     * @param alocacoes   repositório de alocações
     * @param publicador  publicador dos eventos {@code DELETE}
     */
    public ExclusaoEmCascata(ObraRepositorio obras, EtapaRepositorio etapas, OcorrenciaRepositorio ocorrencias,
                             ConsumoRepositorio consumos, AlocacaoRepositorio alocacoes,
                             PublicadorEventos publicador) {
        this.obras = obras;
        this.etapas = etapas;
        this.ocorrencias = ocorrencias;
        this.consumos = consumos;
        this.alocacoes = alocacoes;
        this.publicador = publicador;
    }

    /**
     * Exclui logicamente a obra e tudo o que depende dela.
     *
     * @param obra  obra ativa a excluir
     * @param agora instante da exclusão (gravado em {@code atualizadoEm} de cada registro)
     */
    public void excluirObra(ObraDocumento obra, Instant agora) {
        for (EtapaDocumento etapa : etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())) {
            excluirEtapa(etapa, agora);
        }
        for (AlocacaoDocumento alocacao : alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())) {
            alocacao.marcarExcluido(agora);
            alocacoes.save(alocacao);
            publicador.publicar(TipoOperacao.DELETE, AlocacaoMapper.paraDTO(alocacao));
        }
        AlvaraEmbutido alvara = obra.getAlvara();
        boolean excluiuAlvara = alvara != null && !alvara.isExcluido();
        if (excluiuAlvara) {
            alvara.setExcluido(true);
            alvara.setAtualizadoEm(agora);
        }
        obra.marcarExcluido(agora);
        obras.save(obra);
        if (excluiuAlvara) {
            publicador.publicar(TipoOperacao.DELETE, AlvaraMapper.paraDTO(alvara, obra.getId()));
        }
        publicador.publicar(TipoOperacao.DELETE, ObraMapper.paraDTO(obra));
    }

    /**
     * Exclui logicamente a etapa, suas ocorrências e seus consumos.
     *
     * @param etapa etapa ativa a excluir
     * @param agora instante da exclusão
     */
    public void excluirEtapa(EtapaDocumento etapa, Instant agora) {
        for (OcorrenciaDocumento ocorrencia : ocorrencias.findByEtapaIdAndExcluidoFalseOrderByDataHoraDesc(etapa.getId())) {
            ocorrencia.marcarExcluido(agora);
            ocorrencias.save(ocorrencia);
            publicador.publicar(TipoOperacao.DELETE, OcorrenciaMapper.paraDTO(ocorrencia));
        }
        for (ConsumoDocumento consumo : consumos.findByEtapaIdAndExcluidoFalseOrderByDataDesc(etapa.getId())) {
            consumo.marcarExcluido(agora);
            consumos.save(consumo);
            publicador.publicar(TipoOperacao.DELETE, ConsumoMapper.paraDTO(consumo));
        }
        etapa.marcarExcluido(agora);
        etapas.save(etapa);
        publicador.publicar(TipoOperacao.DELETE, EtapaMapper.paraDTO(etapa));
    }
}
