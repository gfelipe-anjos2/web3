package com.vintediferente.partida.mapper;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.vintediferente.carta.model.Carta;
import com.vintediferente.jogador.model.Jogador;
import com.vintediferente.partida.dto.CartaResposta;
import com.vintediferente.partida.dto.EstadoPartida;
import com.vintediferente.partida.dto.ResultadoRodadaResposta;
import com.vintediferente.partida.model.Partida;
import com.vintediferente.partida.model.Rodada;

@Component
public class PartidaEstadoMapper {

    public EstadoPartida criarEstadoParaJogador(
            String codigo,
            Partida partida,
            Jogador destinatario) {

        boolean souJogador1;

        if (destinatario == partida.getJogador1()) {
            souJogador1 = true;

        } else if (destinatario == partida.getJogador2()) {
            souJogador1 = false;

        } else {
            throw new IllegalArgumentException(
                "Jogador não pertence a esta partida."
            );
        }

        Jogador jogador1 = partida.getJogador1();
        Jogador jogador2 = partida.getJogador2();

        Rodada rodada = partida.getRodadaAtual();

        List<CartaResposta> cartasJogador1 =
            converterCartas(rodada, true, souJogador1);

        List<CartaResposta> cartasJogador2 =
            converterCartas(rodada, false, !souJogador1);

        int pontosJogador1 = somarCartasVisiveis(cartasJogador1);
        int pontosJogador2 = somarCartasVisiveis(cartasJogador2);

        ResultadoRodadaResposta resultadoResposta =
            converterResultado(partida, jogador1, jogador2);

        String vencedorPartida =
            partida.getVencedorPartida() == null
                ? null
                : partida.getVencedorPartida()
                    .getConta().getNickname();

        return new EstadoPartida(
            codigo.toUpperCase(),
            partida.getStatus().name(),
            jogador1.getConta().getNickname(),
            jogador2 == null
                ? null
                : jogador2.getConta().getNickname(),
            jogador1.getVidas(),
            jogador2 == null
                ? null
                : jogador2.getVidas(),
            partida.getNumeroRodada(),
            partida.getVidasEmDisputa(),
            rodada == null ? 0 : rodada.getLimite(),
            pontosJogador1,
            pontosJogador2,
            rodada != null && rodada.isVezJogador1(),
            souJogador1,
            cartasJogador1,
            cartasJogador2,
            resultadoResposta,
            vencedorPartida,
            partida.isAguardandoConfirmacaoResultado(),
            partida.isJogador1ConfirmouResultado(),
            partida.isJogador2ConfirmouResultado(),
            partida.getMotivoFinalizacao(),
            partida.getJogadorDesconectado()
        );
    }

    private ResultadoRodadaResposta converterResultado(
            Partida partida,
            Jogador jogador1,
            Jogador jogador2) {

        Partida.ResultadoRodada resultado =
            partida.getResultadoRodada();

        if (resultado == null) {
            return null;
        }

        String vencedorRodada;

        if (resultado.vencedor() == 0) {
            vencedorRodada = null;

        } else if (resultado.vencedor() == 1) {
            vencedorRodada =
                jogador1.getConta().getNickname();

        } else {
            vencedorRodada =
                jogador2.getConta().getNickname();
        }

        return new ResultadoRodadaResposta(
            resultado.numeroRodada(),
            vencedorRodada,
            resultado.pontosJogador1(),
            resultado.pontosJogador2(),
            resultado.vidasTransferidas(),
            resultado.partidaFinalizada()
        );
    }

    private List<CartaResposta> converterCartas(
            Rodada rodada,
            boolean cartasDoJogador1,
            boolean donoDaMao) {

        List<CartaResposta> resultado = new ArrayList<>();

        if (rodada == null) {
            return resultado;
        }

        List<Carta> cartas =
            rodada.getCartasJogador(cartasDoJogador1);

        
        for (int i = 0; i < cartas.size(); i++) {

            Carta carta = cartas.get(i);

            boolean cartaOculta = !donoDaMao && i == 0;

            if (cartaOculta) {
                resultado.add(
                    new CartaResposta(
                        null,
                        "Carta oculta",
                        null,
                        true,
                        null
                    )
                );

            } else {
                resultado.add(
                    new CartaResposta(
                        carta.getId(),
                        carta.getNome(),
                        carta.getValor(),
                        false,
                        carta.getImagemUrl()
                    )
                );
            }
        }


        return resultado;
    }

    private int somarCartasVisiveis(List<CartaResposta> cartas) {

        int total = 0;

        for (CartaResposta carta : cartas) {
            if (carta.valor() != null) {
                total += carta.valor();
            }
        }

        return total;
    }
}