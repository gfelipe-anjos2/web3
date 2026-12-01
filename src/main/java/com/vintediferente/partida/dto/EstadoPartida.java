package com.vintediferente.partida.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Estado atual da partida, incluindo jogadores, cartas, pontuação e resultado.")
public record EstadoPartida(

    @Schema(description = "Código identificador da partida.", example = "ABC123")
    String codigo,

    @Schema(description = "Situação atual da partida.", example = "EM_ANDAMENTO")
    String status,

    @Schema(description = "Nickname do primeiro jogador.", example = "Gabriel")
    String jogador1,

    @Schema(description = "Nickname do segundo jogador.", example = "Felipe")
    String jogador2,

    @Schema(description = "Quantidade de vidas do jogador 1.", example = "5")
    int vidasJogador1,

    @Schema(description = "Quantidade de vidas do jogador 2.", example = "4")
    Integer vidasJogador2,

    @Schema(description = "Número da rodada atual.", example = "3")
    int numeroRodada,

    @Schema(description = "Quantidade de vidas em disputa.", example = "2")
    int vidasEmDisputa,

    @Schema(description = "Limite utilizado na rodada.", example = "21")
    int limite,

    @Schema(description = "Pontuação acumulada do jogador 1.", example = "15")
    int pontosJogador1,

    @Schema(description = "Pontuação acumulada do jogador 2.", example = "18")
    int pontosJogador2,

    @Schema(description = "Indica se é a vez do jogador 1.", example = "true")
    boolean vezJogador1,

    @Schema(description = "Indica se o jogador que recebeu o estado é o jogador 1.", example = "true")
    boolean souJogador1,

    @Schema(description = "Cartas pertencentes ao jogador 1.")
    List<CartaResposta> cartasJogador1,

    @Schema(description = "Cartas pertencentes ao jogador 2.")
    List<CartaResposta> cartasJogador2,

    @Schema(description = "Resultado da rodada, quando disponível.")
    ResultadoRodadaResposta resultadoRodada,

    @Schema(description = "Nickname do vencedor da partida.", example = "Gabriel")
    String vencedorPartida,

    @Schema(description = "Indica se a partida aguarda confirmação do resultado.", example = "false")
    boolean aguardandoConfirmacaoResultado,

    @Schema(description = "Indica se o jogador 1 confirmou o resultado.", example = "true")
    boolean jogador1ConfirmouResultado,

    @Schema(description = "Indica se o jogador 2 confirmou o resultado.", example = "false")
    boolean jogador2ConfirmouResultado,

    @Schema(description = "Motivo do encerramento da partida.", example = "ABANDONO")
    String motivoFinalizacao,

    @Schema(description = "Nickname do jogador que se desconectou.", example = "Felipe")
    String jogadorDesconectado

) {}