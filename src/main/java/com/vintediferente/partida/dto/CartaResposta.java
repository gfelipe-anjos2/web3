
package com.vintediferente.partida.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Informações de uma carta exibida ao jogador.")
public record CartaResposta(

    @Schema(description = "Identificador da carta.", example = "1")
    Long id,

    @Schema(description = "Nome da carta.", example = "Carta 1")
    String nome,

    @Schema(description = "Valor numérico da carta.", example = "1")
    Integer valor,

    @Schema(description = "Indica se os dados da carta estão ocultos para o jogador.", example = "false")
    boolean oculta,

    @Schema(description = "URL da imagem da carta.", example = "https://deckofcardsapi.com/static/img/AS.png")
    String imagemUrl

) {}
