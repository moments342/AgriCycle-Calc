package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.EntidadeComId;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.comum.Tempo;
import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.talhoes.Talhao;
import com.agricycle.p03.usuarios.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cadastros_emissao")
public class CadastroEmissao extends EntidadeComId {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fazenda_id", nullable = false)
    private Fazenda fazenda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "talhao_id", nullable = false)
    private Talhao talhao;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "entrada_json", columnDefinition = "text")
    private String entradaJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_calculo", nullable = false)
    private TipoCalculoEmissao tipoCalculo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCadastroEmissao estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRegistro status;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected CadastroEmissao() {
    }

    public CadastroEmissao(Usuario usuario, Fazenda fazenda, Talhao talhao, LocalDate dataReferencia) {
        this.usuario = usuario;
        this.fazenda = fazenda;
        this.talhao = talhao;
        this.dataReferencia = dataReferencia;
        this.tipoCalculo = TipoCalculoEmissao.AMONIA_BR;
        this.estado = EstadoCadastroEmissao.RASCUNHO;
        this.status = StatusRegistro.ATIVO;
        this.criadoEm = Tempo.agora();
        this.atualizadoEm = this.criadoEm;
    }

    public void definirEstado(EstadoCadastroEmissao estado) {
        this.estado = estado;
        this.atualizadoEm = Tempo.agora();
    }

    public void salvarEntradaJson(String entradaJson, TipoCalculoEmissao tipoCalculo) {
        this.entradaJson = entradaJson;
        this.tipoCalculo = tipoCalculo;
        this.atualizadoEm = Tempo.agora();
    }

    public void arquivar() {
        this.status = StatusRegistro.ARQUIVADO;
        this.atualizadoEm = Tempo.agora();
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Fazenda getFazenda() {
        return fazenda;
    }

    public Talhao getTalhao() {
        return talhao;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public String getEntradaJson() {
        return entradaJson;
    }

    public TipoCalculoEmissao getTipoCalculo() {
        return tipoCalculo;
    }

    public EstadoCadastroEmissao getEstado() {
        return estado;
    }

    public StatusRegistro getStatus() {
        return status;
    }
}
