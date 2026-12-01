
package com.vintediferente.conta.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.vintediferente.conta.model.Conta;
import com.vintediferente.conta.repository.ContaRepository;
import com.vintediferente.conta.service.ContaService;
import com.vintediferente.conta.service.ContaService.DadosGoogle;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/contas")
public class ContaController {

    private final ContaService contaService;
    private final ContaRepository contaRepository;

    public ContaController(
        ContaService contaService,
        ContaRepository contaRepository
    ) {
        this.contaService = contaService;
        this.contaRepository = contaRepository;
    }

    @PostMapping("/cadastro")
    public ContaResposta cadastrar(
        @RequestBody CadastroRequest request
    ) {
        Conta conta = contaService.cadastrar(
            request.nome(),
            request.email(),
            request.nickname(),
            request.senha()
        );

        return converterResposta(conta);
    }

    @PostMapping("/login")
    public ContaResposta login(
        @RequestBody LoginRequest request,
        HttpServletRequest httpRequest
    ) {
        Conta conta = contaService.autenticar(
            request.email(),
            request.senha()
        );

        criarSessao(httpRequest, conta);

        return converterResposta(conta);
    }

    // PRIMEIRA ETAPA DO LOGIN GOOGLE
    @PostMapping("/google/validar")
    public GoogleValidacaoResposta validarLoginGoogle(
        @RequestBody GoogleLoginRequest request
    ) {
        DadosGoogle dados = contaService.obterDadosGoogle(
            request.idToken()
        );

        // Não vincula automaticamente uma conta tradicional.
        if (contaRepository.existsByEmail(dados.email())) {
            throw new IllegalArgumentException(
                "Este e-mail já possui uma conta. "
                + "Entre pelo login tradicional."
            );
        }

        return new GoogleValidacaoResposta(
            true,
            dados.nome(),
            "Informe um nickname para concluir seu cadastro.",
            null
        );
    }

    // SEGUNDA ETAPA DO LOGIN GOOGLE
    @PostMapping("/google/cadastro")
    public GoogleValidacaoResposta cadastrarComGoogle(
        @RequestBody GoogleCadastroRequest request,
        HttpServletRequest httpRequest
    ) {
        Conta conta = contaService.cadastrarComGoogle(
            request.idToken(),
            request.nickname()
        );

        criarSessao(httpRequest, conta);

        return new GoogleValidacaoResposta(
            false,
            null,
            "Cadastro Google realizado com sucesso!",
            converterResposta(conta)
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        HttpServletRequest httpRequest
    ) {
        HttpSession sessao = httpRequest.getSession(false);

        if (sessao != null) {
            sessao.invalidate();
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/sessao")
    public ContaResposta verificarSessao(HttpSession sessao) {
        Long contaId = (Long) sessao.getAttribute("contaId");

        if (contaId == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Você precisa fazer login."
            );
        }

        Conta conta = contaRepository.findById(contaId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "A conta da sessão não foi encontrada."
            ));

        return converterResposta(conta);
    }

    private void criarSessao(
        HttpServletRequest httpRequest,
        Conta conta
    ) {
        HttpSession sessaoAnterior =
            httpRequest.getSession(false);

        if (sessaoAnterior != null) {
            sessaoAnterior.invalidate();
        }

        HttpSession sessao = httpRequest.getSession(true);
        sessao.setAttribute("contaId", conta.getId());
    }

    private ContaResposta converterResposta(Conta conta) {
        return new ContaResposta(
            conta.getId(),
            conta.getNome(),
            conta.getEmail(),
            conta.getNickname()
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> tratarErro(
        IllegalArgumentException erro
    ) {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(Map.of("mensagem", erro.getMessage()));
    }

    public record CadastroRequest(
        String nome,
        String email,
        String nickname,
        String senha
    ) {}

    public record LoginRequest(
        String email,
        String senha
    ) {}

    public record GoogleLoginRequest(
        String idToken
    ) {}

    public record GoogleCadastroRequest(
        String idToken,
        String nickname
    ) {}

    public record GoogleValidacaoResposta(
        boolean cadastroNecessario,
        String nome,
        String mensagem,
        ContaResposta conta
    ) {}

    public record ContaResposta(
        Long id,
        String nome,
        String email,
        String nickname
    ) {}
}
