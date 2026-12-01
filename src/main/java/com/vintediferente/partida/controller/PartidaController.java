
package com.vintediferente.partida.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.vintediferente.conta.model.Conta;
import com.vintediferente.conta.repository.ContaRepository;
import com.vintediferente.partida.dto.EstadoPartida;
import com.vintediferente.partida.model.Partida;
import com.vintediferente.partida.service.PartidaNotificacaoService;
import com.vintediferente.partida.service.PartidaService;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/partidas")
@Tag(
    name = "Partidas",
    description = "Operações para criação, entrada, consulta e gerenciamento de partidas."
)
public class PartidaController {

    private final PartidaService partidaService;
    private final ContaRepository contaRepository;
    private final PartidaNotificacaoService notificacaoService;

    public PartidaController(
        PartidaService partidaService,
        ContaRepository contaRepository,
        PartidaNotificacaoService notificacaoService
    ) {
        this.partidaService = partidaService;
        this.contaRepository = contaRepository;
        this.notificacaoService = notificacaoService;
    }

    @Operation(
        summary = "Criar partida",
        description = "Cria uma nova partida para a conta autenticada."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Partida criada com sucesso."),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado.")
    })
    @PostMapping
    public CriarPartidaResposta criarPartida(
        HttpSession sessao
    ) {
        Conta conta = buscarContaDaSessao(sessao);

        String codigo = partidaService.criarPartida(conta);

        Partida partida = partidaService.buscarPartida(codigo);

        notificacaoService.enviarEstado(codigo, partida);

        return new CriarPartidaResposta(codigo);

    }

    @Schema(description = "Informações resumidas de uma sala disponível.")
    public record SalaDisponivelResposta(

        @Schema(description = "Código identificador da partida.", example = "ABC123")
        String codigo,

        @Schema(description = "Nickname do jogador que criou a partida.", example = "Gabriel")
        String criador

    ) {}

    @Operation(
        summary = "Entrar em partida",
        description = "Permite que uma conta autenticada entre em uma partida disponível."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Entrada realizada com sucesso."),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
        @ApiResponse(responseCode = "400", description = "Não foi possível entrar na partida.")
    })
    @PostMapping("/{codigo}/entrar")
    public EstadoPartida entrarPartida(
        @PathVariable String codigo,
        HttpSession sessao
    ) {
        Conta conta = buscarContaDaSessao(sessao);

        Partida partida = partidaService.entrarPartida(
            codigo,
            conta
        );

        notificacaoService.enviarEstado(codigo, partida);

        return notificacaoService.criarEstadoParaJogador(
            codigo,
            partida,
            partida.getJogador2()
        );
    }

    private Conta buscarContaDaSessao(HttpSession sessao) {
        Long contaId = (Long) sessao.getAttribute("contaId");

        if (contaId == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Você precisa fazer login novamente."
            );
        }

        return contaRepository.findById(contaId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "A conta da sessão não foi encontrada."
            ));
    }

    @Operation(
        summary = "Buscar partida",
        description = "Retorna o estado da partida para o jogador autenticado."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado da partida retornado."),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
        @ApiResponse(responseCode = "403", description = "A conta não pertence à partida."),
        @ApiResponse(responseCode = "404", description = "Partida não encontrada.")
    })
    @GetMapping("/{codigo}")
    public EstadoPartida buscarPartida(
        @PathVariable String codigo,
        HttpSession sessao
    ) {
        Conta conta = buscarContaDaSessao(sessao);

        Partida partida = partidaService.buscarPartida(codigo);

        if (partida == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Partida não encontrada."
            );
        }

        boolean jogador1 =
            partida.getJogador1().getConta().getId().equals(conta.getId());

        boolean jogador2 =
            partida.getJogador2() != null
            && partida.getJogador2().getConta().getId().equals(conta.getId());

        if (!jogador1 && !jogador2) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Esta conta não pertence à partida."
            );
        }

        return notificacaoService.criarEstadoParaJogador(
            codigo,
            partida,
            jogador1 ? partida.getJogador1() : partida.getJogador2()
        );
    }

    
    @Operation(
        summary = "Iniciar partida",
        description = "Inicia a partida, caso a conta autenticada tenha permissão."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Partida iniciada com sucesso."),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
        @ApiResponse(responseCode = "400", description = "Não foi possível iniciar a partida.")
    })
    @PostMapping("/{codigo}/iniciar")
    public ResponseEntity<?> iniciarPartida(@PathVariable String codigo,HttpSession sessao) {
        Conta conta = buscarContaDaSessao(sessao);

        Partida partida = partidaService.iniciarPartida(
            codigo,
            conta
        );

        notificacaoService.enviarEstado(codigo, partida);

        return ResponseEntity.ok(
            Map.of("mensagem", "Partida iniciada com sucesso.")
        );
    }


    @Schema(description = "Resposta retornada após a criação de uma partida.")
    public record CriarPartidaResposta(

        @Schema(description = "Código identificador da partida criada.", example = "ABC123")
        String codigo

    ) {}

    @Operation(
        summary = "Listar partidas disponíveis",
        description = "Retorna as partidas que ainda aceitam outro jogador."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Lista de partidas disponíveis retornada."
    )
    @GetMapping("/disponiveis")
        public List<SalaDisponivelResposta> listarPartidasDisponiveis() {

            Map<String, Partida> partidas =
                partidaService.listarPartidasDisponiveis();

            List<SalaDisponivelResposta> salas = new ArrayList<>();

            partidas.forEach((codigo, partida) -> {
                String criador = partida.getJogador1()
                    .getConta()
                    .getNickname();

                salas.add(new SalaDisponivelResposta(
                    codigo,
                    criador
                ));
            });

            return salas;
        }
}
