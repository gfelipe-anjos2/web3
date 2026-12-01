package com.vintediferente.partida.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado de uma rodada da partida.")
public record ResultadoRodadaResposta(

    @Schema(description = "Número da rodada.", example = "2")
    int numeroRodada,

    @Schema(description = "Jogador vencedor da rodada.", example = "Gabriel")
    String vencedor,

    @Schema(description = "Pontuação do jogador 1.", example = "15")
    int pontosJogador1,

    @Schema(description = "Pontuação do jogador 2.", example = "12")
    int pontosJogador2,

    @Schema(description = "Quantidade de vidas transferidas entre os jogadores.", example = "2")
    int vidasTransferidas,

    @Schema(description = "Indica se a partida foi finalizada após esta rodada.", example = "false")
    boolean partidaFinalizada

) {}