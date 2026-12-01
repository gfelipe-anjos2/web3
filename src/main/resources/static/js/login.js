
const formulario = document.getElementById("formLogin");
const mensagem = document.getElementById("mensagem");
const botao = document.getElementById("botaoLogin");

let idTokenGoogle = null;

// Mostra uma confirmação quando o usuário acabou de se cadastrar.
const parametros = new URLSearchParams(window.location.search);

if (parametros.get("cadastro") === "sucesso") {
    mensagem.textContent =
        "Cadastro realizado! Agora entre com sua conta.";

    mensagem.style.color = "#79d49b";
}

// LOGIN TRADICIONAL
formulario.addEventListener("submit", async (evento) => {
    evento.preventDefault();

    mensagem.textContent = "";
    botao.disabled = true;
    botao.textContent = "Entrando...";

    const dados = {
        email: document.getElementById("email").value.trim(),
        senha: document.getElementById("senha").value
    };

    try {
        const resposta = await fetch("/api/contas/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(dados)
        });

        const resultado = await resposta.json();

        if (!resposta.ok) {
            throw new Error(
                resultado.mensagem || "Não foi possível entrar."
            );
        }

        mensagem.textContent = "Login realizado! Abrindo o menu...";
        mensagem.style.color = "#79d49b";

        window.location.href = "/menu.html";

    } catch (erro) {
        mensagem.textContent = erro.message;
        mensagem.style.color = "#ff8888";

    } finally {
        botao.disabled = false;
        botao.textContent = "Entrar";
    }
});

// RECEBE A RESPOSTA DO GOOGLE
async function receberRespostaGoogle(respostaGoogle) {

    idTokenGoogle = respostaGoogle.credential;

    if (!idTokenGoogle) {
        mensagem.textContent =
            "Não foi possível obter a credencial do Google.";

        mensagem.style.color = "#ff8888";
        return;
    }

    mensagem.textContent = "Validando sua conta Google...";
    mensagem.style.color = "#aab8ae";

    try {
        const resposta = await fetch("/api/contas/google/validar", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                idToken: idTokenGoogle
            })
        });

        const resultado = await resposta.json();

        if (!resposta.ok) {
            throw new Error(
                resultado.mensagem || "Não foi possível validar sua conta."
            );
        }

        if (resultado.cadastroNecessario) {
            mostrarCampoNickname(resultado.nome);
        }

    } catch (erro) {
        mensagem.textContent = erro.message;
        mensagem.style.color = "#ff8888";
        idTokenGoogle = null;
    }
}

// MOSTRA O CAMPO DE NICKNAME PARA NOVAS CONTAS
function mostrarCampoNickname(nome) {

    const areaGoogle = document.getElementById("googleButton")
        .parentElement;

    let areaNickname = document.getElementById("areaNickname");

    if (!areaNickname) {
        areaNickname = document.createElement("div");
        areaNickname.id = "areaNickname";

        areaNickname.style.marginTop = "20px";

        const titulo = document.createElement("p");
        titulo.textContent = `Olá, ${nome}! Escolha seu nickname:`;
        titulo.style.color = "#ffffff";

        const campo = document.createElement("input");
        campo.id = "nicknameGoogle";
        campo.type = "text";
        campo.placeholder = "Digite seu nickname";
        campo.maxLength = 30;
        campo.autocomplete = "nickname";
        campo.required = true;

        campo.style.width = "100%";
        campo.style.boxSizing = "border-box";
        campo.style.padding = "12px";
        campo.style.marginBottom = "12px";
        campo.style.borderRadius = "7px";
        campo.style.border = "1px solid #52675a";
        campo.style.background = "#101c16";
        campo.style.color = "#ffffff";

        const botaoCadastro = document.createElement("button");
        botaoCadastro.type = "button";
        botaoCadastro.textContent = "Concluir cadastro";
        botaoCadastro.style.width = "100%";
        botaoCadastro.style.padding = "12px";
        botaoCadastro.style.border = "none";
        botaoCadastro.style.borderRadius = "7px";
        botaoCadastro.style.background = "#d9b85f";
        botaoCadastro.style.color = "#101c16";
        botaoCadastro.style.cursor = "pointer";

        botaoCadastro.addEventListener("click", concluirCadastroGoogle);

        areaNickname.appendChild(titulo);
        areaNickname.appendChild(campo);
        areaNickname.appendChild(botaoCadastro);

        areaGoogle.appendChild(areaNickname);
    }

    areaNickname.style.display = "block";

    document.getElementById("googleButton").style.display = "none";

    mensagem.textContent =
        "Sua conta Google foi validada. Falta escolher seu nickname.";

    mensagem.style.color = "#79d49b";
}

// CONCLUI O CADASTRO GOOGLE
async function concluirCadastroGoogle() {

    const campoNickname = document.getElementById("nicknameGoogle");
    const botaoCadastro = document.querySelector(
        "#areaNickname button"
    );

    const nickname = campoNickname.value.trim();

    if (!nickname) {
        mensagem.textContent = "Informe um nickname.";
        mensagem.style.color = "#ff8888";
        campoNickname.focus();
        return;
    }

    if (!idTokenGoogle) {
        mensagem.textContent =
            "A validação do Google expirou. Tente novamente.";

        mensagem.style.color = "#ff8888";
        return;
    }

    botaoCadastro.disabled = true;
    botaoCadastro.textContent = "Cadastrando...";

    mensagem.textContent = "Concluindo seu cadastro...";
    mensagem.style.color = "#aab8ae";

    try {
        const resposta = await fetch("/api/contas/google/cadastro", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                idToken: idTokenGoogle,
                nickname: nickname
            })
        });

        const resultado = await resposta.json();

        if (!resposta.ok) {
            throw new Error(
                resultado.mensagem || "Não foi possível concluir o cadastro."
            );
        }

        mensagem.textContent =
            "Cadastro realizado! Abrindo o menu...";

        mensagem.style.color = "#79d49b";

        idTokenGoogle = null;

        window.location.href = "/menu.html";

    } catch (erro) {
        mensagem.textContent = erro.message;
        mensagem.style.color = "#ff8888";

        botaoCadastro.disabled = false;
        botaoCadastro.textContent = "Concluir cadastro";
    }
}

// INICIALIZA O BOTÃO DO GOOGLE
function inicializarGoogle() {

    if (!window.google || !window.google.accounts) {
        setTimeout(inicializarGoogle, 300);
        return;
    }

    google.accounts.id.initialize({
        client_id: "112999052807-1enpqs9er3dlv54dmu3dkcp5q0jhugdv.apps.googleusercontent.com",
        callback: receberRespostaGoogle
    });

    google.accounts.id.renderButton(
        document.getElementById("googleButton"),
        {
            theme: "filled_black",
            size: "large",
            shape: "rectangular",
            text: "continue_with",
            width: 280
        }
    );
}

inicializarGoogle();
