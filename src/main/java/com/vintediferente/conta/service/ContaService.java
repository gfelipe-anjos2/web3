
package com.vintediferente.conta.service;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vintediferente.conta.model.Conta;
import com.vintediferente.conta.repository.ContaRepository;

@Service
public class ContaService {

    private final ContaRepository contaRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtDecoder googleJwtDecoder;

    private final SecureRandom secureRandom = new SecureRandom();

    public ContaService(
        ContaRepository contaRepository,
        @Qualifier("googleJwtDecoder") JwtDecoder googleJwtDecoder
    ) {
        this.contaRepository = contaRepository;
        this.googleJwtDecoder = googleJwtDecoder;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Transactional
    public Conta cadastrar(
        String nome,
        String email,
        String nickname,
        String senha
    ) {
        validarCadastro(nome, email, nickname, senha);

        email = email.trim().toLowerCase();
        nickname = nickname.trim();

        if (contaRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                "Este e-mail já está cadastrado."
            );
        }

        if (contaRepository.existsByNickname(nickname)) {
            throw new IllegalArgumentException(
                "Este nickname já está em uso."
            );
        }

        String senhaHash = passwordEncoder.encode(senha);

        Conta conta = new Conta(
            nome.trim(),
            email,
            nickname,
            senhaHash
        );

        return contaRepository.save(conta);
    }

    public Conta autenticar(String email, String senha) {
        if (email == null || email.isBlank()
            || senha == null || senha.isBlank()) {
            throw new IllegalArgumentException(
                "Informe o e-mail e a senha."
            );
        }

        Conta conta = contaRepository
            .findByEmail(email.trim().toLowerCase())
            .orElseThrow(() -> new IllegalArgumentException(
                "E-mail ou senha incorretos."
            ));

        if (!passwordEncoder.matches(senha, conta.getSenhaHash())) {
            throw new IllegalArgumentException(
                "E-mail ou senha incorretos."
            );
        }

        return conta;
    }

    // Valida o ID Token e extrai os dados confirmados pelo Google.
    public DadosGoogle obterDadosGoogle(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException(
                "Token do Google não informado."
            );
        }

        try {
            Jwt jwt = googleJwtDecoder.decode(idToken);

            String email = jwt.getClaimAsString("email");
            String nome = jwt.getClaimAsString("name");
            String subject = jwt.getSubject();
            Boolean emailVerificado =
                jwt.getClaimAsBoolean("email_verified");

            if (subject == null || subject.isBlank()
                || email == null || email.isBlank()
                || nome == null || nome.isBlank()
                || !Boolean.TRUE.equals(emailVerificado)) {

                throw new IllegalArgumentException(
                    "A conta Google não possui os dados necessários "
                    + "ou o e-mail não foi verificado."
                );
            }

            return new DadosGoogle(
                nome.trim(),
                email.trim().toLowerCase()
            );

        } catch (JwtException erro) {
            throw new IllegalArgumentException(
                "O token do Google é inválido ou expirou."
            );
        }
    }

    // Cria uma conta usando os dados extraídos do token validado.
    @Transactional
    public Conta cadastrarComGoogle(
        String idToken,
        String nickname
    ) {
        DadosGoogle dados = obterDadosGoogle(idToken);

        if (nickname == null || nickname.isBlank()) {
            throw new IllegalArgumentException(
                "Informe um nickname."
            );
        }

        nickname = nickname.trim();

        if (nickname.length() > 30) {
            throw new IllegalArgumentException(
                "O nickname deve possuir no máximo 30 caracteres."
            );
        }

        if (dados.nome().length() > 100) {
            throw new IllegalArgumentException(
                "O nome recebido do Google é muito longo."
            );
        }

        if (contaRepository.existsByEmail(dados.email())) {
            throw new IllegalArgumentException(
                "Este e-mail já está cadastrado."
            );
        }

        if (contaRepository.existsByNickname(nickname)) {
            throw new IllegalArgumentException(
                "Este nickname já está em uso."
            );
        }

        // A conta Google não recebe uma senha conhecida pelo usuário.
        // Um valor aleatório é armazenado para preservar o modelo atual.
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String senhaAleatoria = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);

        String senhaHash = passwordEncoder.encode(senhaAleatoria);

        Conta conta = new Conta(
            dados.nome(),
            dados.email(),
            nickname,
            senhaHash
        );

        return contaRepository.save(conta);
    }

    private void validarCadastro(
        String nome,
        String email,
        String nickname,
        String senha
    ) {
        if (nome == null || nome.isBlank()
            || email == null || email.isBlank()
            || nickname == null || nickname.isBlank()
            || senha == null || senha.isBlank()) {
            throw new IllegalArgumentException(
                "Preencha todos os campos."
            );
        }

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                "Informe um e-mail válido."
            );
        }

        if (senha.length() < 8) {
            throw new IllegalArgumentException(
                "A senha deve possuir pelo menos 8 caracteres."
            );
        }
    }

    public record DadosGoogle(
        String nome,
        String email
    ) {}
}
