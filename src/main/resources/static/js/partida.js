
import { Client } from "https://cdn.jsdelivr.net/npm/@stomp/stompjs/+esm";

let cliente = null;
let codigoPartida = "";
let inscricao = null;
let partidaEmAndamento = false;
let minhaVez = false;
let contaId = null;
let resultadoExibido = null;
let decisaoEnviada = false;

const elemento = (id) => document.getElementById(id);

// ========================================
// INICIALIZAÇÃO
// ========================================

async function iniciarPartida() {
    const sessaoValida = await verificarSessao();

    if (!sessaoValida) {
        return;
    }

    codigoPartida = new URLSearchParams(
        window.location.search
    ).get("codigo");

    if (!codigoPartida) {
        window.location.replace("/menu.html");
        return;
    }

    codigoPartida = codigoPartida.trim().toUpperCase();

    await conectarNaSala();
}

async function verificarSessao() {
    try {
        const resposta = await fetch("/api/contas/sessao");

        if (!resposta.ok) {
            window.location.replace("/login.html");
            return false;
        }

        const conta = await resposta.json();

        contaId = conta.id;
        elemento("usuarioLogado").textContent = conta.nickname;

        return true;

    } catch (erro) {
        window.location.replace("/login.html");
        return false;
    }
}

// ========================================
// CONEXÃO
// ========================================

function atualizarConexao(texto, conectado = false) {
    elemento("conexao").textContent = texto;

    const indicador = document.querySelector(".status-indicador");

    indicador.style.backgroundColor = conectado
        ? "#3b9b68"
        : "#bd625d";
}

async function lerResposta(resposta) {
    const resultado = await resposta.json().catch(() => ({}));

    if (!resposta.ok) {
        throw new Error(
            resultado.mensagem || "Não foi possível realizar a operação."
        );
    }

    return resultado;
}

async function conectarNaSala() {
    atualizarConexao("Conectando...");

    cliente = new Client({
        brokerURL: `${window.location.protocol === "https:" ? "wss" : "ws"}://${window.location.host}/ws`,

        onConnect: () => {
            atualizarConexao("Conectado", true);

            inscricao = cliente.subscribe(
                `/topic/partidas/${codigoPartida}/jogador/${contaId}`,
                (mensagem) => {
                    const estado = JSON.parse(mensagem.body);
                    atualizarTela(estado);
                }
            );

            consultarPartida();
        },

        onStompError: (erro) => {
            atualizarConexao("Erro na comunicação");

            elemento("mensagem").textContent =
                erro.headers?.message || "Erro WebSocket.";
        },

        onWebSocketError: () => {
            atualizarConexao("Falha na conexão");

            elemento("mensagem").textContent =
                "Não foi possível conectar ao servidor.";
        },

        onDisconnect: () => {
            atualizarConexao("Desconectado");

            elemento("comprar").disabled = true;
            elemento("passar").disabled = true;

            partidaEmAndamento = false;
        }
    });

    cliente.activate();
}

// ========================================
// CONSULTAR ESTADO DA PARTIDA
// ========================================

async function consultarPartida() {
    try {
        const resposta = await fetch(
            `/api/partidas/${encodeURIComponent(codigoPartida)}`
        );

        const estado = await lerResposta(resposta);

        atualizarTela(estado);

    } catch (erro) {
        elemento("mensagem").textContent = erro.message;
    }
}

async function consultarPowerUps() {
    try {
        const resposta = await fetch(
            `/api/partidas/${encodeURIComponent(codigoPartida)}/power-ups`
        );

        const powerUps = await lerResposta(resposta);

        renderizarPowerUps(powerUps);

    } catch (erro) {
        elemento("powerUps").textContent = erro.message;
    }
}

// ========================================
// POWER-UPS
// ========================================

function renderizarPowerUps(powerUps) {
    const container = elemento("powerUps");

    container.replaceChildren();

    if (powerUps.length === 0) {
        const mensagem = document.createElement("p");
        mensagem.textContent =
            "Você não possui Power-Ups disponíveis.";

        container.appendChild(mensagem);
        return;
    }

    powerUps.forEach((powerUp) => {
        const item = document.createElement("div");
        item.className = "powerup-card";

        const nome = document.createElement("h3");
        nome.textContent = powerUp.nome;

        const descricao = document.createElement("p");
        descricao.textContent = powerUp.descricao;

        const botao = document.createElement("button");
        botao.className = "botao-powerup";
        botao.textContent = "Usar Power-Up";
        botao.disabled = !partidaEmAndamento || !minhaVez;

        botao.addEventListener("click", () => {
            usarPowerUp(powerUp.id);
        });

        item.appendChild(nome);
        item.appendChild(descricao);
        item.appendChild(botao);

        container.appendChild(item);
    });
}

function usarPowerUp(powerUpId) {
    if (!cliente || !cliente.connected) {
        elemento("mensagem").textContent =
            "Você não está conectado.";
        return;
    }

    if (!partidaEmAndamento) {
        elemento("mensagem").textContent =
            "A partida não está em andamento.";
        return;
    }

    if (!minhaVez) {
        elemento("mensagem").textContent =
            "Aguarde sua vez para usar um Power-Up.";
        return;
    }

    cliente.publish({
        destination: "/app/partidas/power-up",
        body: JSON.stringify({
            codigo: codigoPartida,
            powerUpId: powerUpId
        })
    });
}

// ========================================
// AÇÕES DO JOGO
// ========================================

elemento("comprar").addEventListener("click", () => {
    enviarAcao("/app/partidas/comprar");
});

elemento("passar").addEventListener("click", () => {
    enviarAcao("/app/partidas/passar");
});

function enviarAcao(destino) {
    if (!cliente || !cliente.connected) {
        elemento("mensagem").textContent =
            "Você não está conectado.";
        return;
    }

    if (!partidaEmAndamento) {
        elemento("mensagem").textContent =
            "A partida não está em andamento.";
        return;
    }

    cliente.publish({
        destination: destino,
        body: JSON.stringify({
            codigo: codigoPartida
        })
    });
}

// ========================================
// CARTAS
// ========================================


function renderizarCartas(containerId, cartas) {
    const container = elemento(containerId);

    container.replaceChildren();

    cartas.forEach((carta) => {
        const elementoCarta = document.createElement("div");

        elementoCarta.className = carta.oculta
            ? "carta carta-oculta"
            : "carta";

        if (carta.oculta) {
            elementoCarta.textContent = "?";
            elementoCarta.title = "Carta escondida";

        } else {
            const imagem = document.createElement("img");

            imagem.src = carta.imagemUrl;
            imagem.alt = carta.nome;
            imagem.className = "imagem-carta";

            elementoCarta.appendChild(imagem);
        }

        container.appendChild(elementoCarta);
    });
}


// ========================================
// ATUALIZAÇÃO DA TELA
// ========================================

function atualizarTela(estado) {

    if (estado.status === "AGUARDANDO_JOGADOR") {
        window.location.replace(
            `/lobby.html?codigo=${encodeURIComponent(codigoPartida)}`
        );
        return;
    }

    elemento("jogador1").textContent =
        estado.jogador1 || "Aguardando";

    elemento("jogador2").textContent =
        estado.jogador2 || "Aguardando jogador";

    elemento("vidas1").textContent =
        estado.vidasJogador1 ?? "-";

    elemento("vidas2").textContent =
        estado.vidasJogador2 ?? "-";

    elemento("numeroRodada").textContent =
        estado.numeroRodada ?? "-";

    elemento("aposta").textContent =
        estado.vidasEmDisputa ?? "-";

    elemento("limite").textContent =
        estado.limite ?? "-";

    elemento("pontos1").textContent =
        estado.pontosJogador1 ?? 0;

    elemento("pontos2").textContent =
        estado.pontosJogador2 ?? 0;

    renderizarCartas(
        "cartas1",
        estado.cartasJogador1 || []
    );

    renderizarCartas(
        "cartas2",
        estado.cartasJogador2 || []
    );

    elemento("vez").textContent =
        estado.status === "EM_ANDAMENTO"
            ? `Vez de: ${estado.vezJogador1 ? estado.jogador1 : estado.jogador2}`
            : `Status: ${estado.status}`;

    partidaEmAndamento =
    estado.status === "EM_ANDAMENTO" &&
        !estado.aguardandoConfirmacaoResultado;

    minhaVez =
        estado.vezJogador1 === estado.souJogador1;
    const painelJogador1 = elemento("painelJogador1");
    const painelJogador2 = elemento("painelJogador2");

    painelJogador1.classList.toggle(
        "jogador-ativo",
        estado.status === "EM_ANDAMENTO" &&
        estado.vezJogador1
    );

    painelJogador2.classList.toggle(
        "jogador-ativo",
        estado.status === "EM_ANDAMENTO" &&
        !estado.vezJogador1
    );

    elemento("comprar").disabled =
        !partidaEmAndamento || !minhaVez;

    elemento("passar").disabled =
        !partidaEmAndamento || !minhaVez;

    consultarPowerUps();

    mostrarResultado(estado);
}

// ========================================
// ENCERRAMENTO DA CONEXÃO
// ========================================

window.addEventListener("beforeunload", () => {
    if (inscricao) {
        inscricao.unsubscribe();
    }

    if (cliente) {
        cliente.deactivate();
    }
});



function mostrarResultado(estado) {
    const resultado = estado.resultadoRodada;
    const painel = elemento("painelResultado");

    if (!resultado) {
        painel.hidden = true;
        resultadoExibido = null;
        decisaoEnviada = false;
        return;
    }

    const botaoContinuar = elemento("botaoResultado");
    const botaoVoltar = elemento("botaoVoltarMenu");
    const mensagem = elemento("estadoConfirmacao");

    painel.hidden = false;

    // ========================================
    // VITÓRIA POR ABANDONO
    // ========================================

    if (estado.motivoFinalizacao === "ABANDONO") {

        const identificador = "ABANDONO";

        if (resultadoExibido !== identificador) {
            resultadoExibido = identificador;

            elemento("tituloResultado").textContent =
                `${estado.vencedorPartida} venceu por abandono!`;

            elemento("descricaoResultado").textContent =
                `${estado.jogadorDesconectado} saiu da partida.`;

            elemento("vidasResultado").textContent =
                "A partida foi encerrada após o tempo de reconexão.";

            elemento("nomeResultado1").textContent =
                estado.jogador1 || "Jogador 1";

            elemento("nomeResultado2").textContent =
                estado.jogador2 || "Jogador 2";

            elemento("pontosResultado1").textContent =
                resultado.pontosJogador1;

            elemento("pontosResultado2").textContent =
                resultado.pontosJogador2;
        }

        botaoContinuar.hidden = true;
        botaoContinuar.disabled = true;

        botaoVoltar.hidden = false;
        botaoVoltar.disabled = false;
        botaoVoltar.textContent = "Voltar ao lobby";

        mensagem.textContent =
            "Seu adversário não reconectou dentro de 10 segundos. Você venceu!";

        return;
    }

    // ========================================
    // RESULTADO NORMAL
    // ========================================

    const identificador = JSON.stringify(resultado);

    if (resultadoExibido !== identificador) {
        resultadoExibido = identificador;
        decisaoEnviada = false;

        elemento("nomeResultado1").textContent =
            estado.jogador1 || "Jogador 1";

        elemento("nomeResultado2").textContent =
            estado.jogador2 || "Jogador 2";

        elemento("pontosResultado1").textContent =
            resultado.pontosJogador1;

        elemento("pontosResultado2").textContent =
            resultado.pontosJogador2;

        if (resultado.vencedor === null) {
            elemento("tituloResultado").textContent =
                "Rodada empatada!";

            elemento("descricaoResultado").textContent =
                "Os jogadores empataram. A rodada será repetida.";

            elemento("vidasResultado").textContent =
                "Nenhuma vida foi transferida.";

        } else {
            elemento("tituloResultado").textContent =
                `${resultado.vencedor} venceu a rodada!`;

            elemento("descricaoResultado").textContent =
                `Resultado da rodada ${resultado.numeroRodada}.`;

            elemento("vidasResultado").textContent =
                `${resultado.vidasTransferidas} vida(s) transferida(s) para o vencedor.`;
        }
    }

    const souJogador1 = estado.souJogador1;

    const euConfirmei = souJogador1
        ? estado.jogador1ConfirmouResultado
        : estado.jogador2ConfirmouResultado;

    const adversarioConfirmou = souJogador1
        ? estado.jogador2ConfirmouResultado
        : estado.jogador1ConfirmouResultado;

    if (
        estado.jogador1ConfirmouResultado &&
        estado.jogador2ConfirmouResultado
    ) {
        if (estado.status === "FINALIZADA") {
            window.location.replace("/menu.html");
        }

        return;
    }

    if (euConfirmei || decisaoEnviada) {
        botaoContinuar.disabled = true;
        botaoVoltar.disabled = true;

        mensagem.textContent = adversarioConfirmou
            ? "Confirmações recebidas. Aguarde a atualização da partida..."
            : "Aguardando o outro jogador confirmar...";

        return;
    }

    mensagem.textContent = adversarioConfirmou
        ? "O outro jogador já confirmou. Escolha sua opção."
        : "Escolha o que deseja fazer.";

    botaoContinuar.disabled = false;
    botaoVoltar.disabled = false;

    if (resultado.partidaFinalizada) {
        elemento("tituloResultado").textContent =
            `${estado.vencedorPartida} venceu a partida!`;

        elemento("descricaoResultado").textContent =
            "A partida chegou ao fim. Confirme para voltar ao menu.";

        botaoContinuar.hidden = true;
        botaoVoltar.hidden = false;

    } else {
        botaoContinuar.hidden = false;
        botaoVoltar.hidden = false;
    }
}


function confirmarResultado(continuar) {
    if (!cliente || !cliente.connected) {
        elemento("estadoConfirmacao").textContent =
            "Você não está conectado ao servidor.";
        return;
    }

    if (decisaoEnviada) {
        return;
    }

    decisaoEnviada = true;

    elemento("botaoResultado").disabled = true;
    elemento("botaoVoltarMenu").disabled = true;

    elemento("estadoConfirmacao").textContent =
        "Aguardando o outro jogador confirmar...";

    cliente.publish({
        destination: "/app/partidas/resultado/confirmar",
        body: JSON.stringify({
            codigo: codigoPartida,
            continuar: continuar
        })
    });
}

elemento("botaoResultado").addEventListener("click", () => {
    confirmarResultado(true);
});

elemento("botaoVoltarMenu").addEventListener("click", () => {

    if (cliente) {
        cliente.deactivate();
    }

    window.location.replace("/menu.html");
});


// ========================================
// EXECUTAR
// ========================================

iniciarPartida();
