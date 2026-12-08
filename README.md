# West Group GAME HUB

Duas publicações de demonstração para teste e aprovação: **NR13 — PC + Smartphone (2.0.0)** e **NR13 — PC + Smartphone Compacto (2.1.1)**. Cada jogo tem seis missões e dois perfis WebGL no seu pacote SCORM 1.2.

Site: https://rogerioesandrade.github.io/west-prime-game-hub/

## Perfis

- **Computador:** texturas e sombras de maior qualidade, teclado e mouse.
- **Smartphone:** texturas compactadas, sombras reduzidas, controles de toque e uso em paisagem. A interface mantém resolução própria para preservar a nitidez dos textos.

O navegador baixa somente o perfil escolhido. Ambos preservam quatro pesos de deformação do personagem. A cena aprovada foi mantida; a exportação foi feita em uma cópia isolada do projeto.

## Organização e publicação

- public/: HUB, apresentação e player com progresso local.
- game-release.json: versão, tamanho e SHA-256 do pacote e de cada arquivo.
- scripts/build.py: verifica o ZIP e monta o site em dist.
- scripts/validate.py: verifica links e integridade da saída.
- .github/workflows/pages.yml: publicação automática a partir de main.

O pacote compilado fica na GitHub Release **nr13-galpao-v2.0.0**, como pré-lançamento para aprovação, com o arquivo **WG_NR13_GALPAO_SCORM12_PC_SMARTPHONE_v2.0.0.zip**. Não contém o projeto Unity nem os ativos fontes. A versão anterior permanece em sua release histórica.

Para atualizar: publicar primeiro o ZIP na release, atualizar o manifesto e enviar as alterações para main. A automação baixa o pacote, verifica os hashes, monta e publica no GitHub Pages. Não colocar ZIPs ou dist no histórico Git.

## Prévia local

    python scripts/build.py --game-zip /caminho/WG_NR13_GALPAO_SCORM12_PC_SMARTPHONE_v2.0.0.zip --compact-zip /caminho/WG_NR13_COMPACTO_SCORM12_PC_SMARTPHONE_v2.1.1.zip --super-west-zip /caminho/SuperWest-Unity-WebGL-SCORM12.zip
    python scripts/validate.py
    python -m http.server 8080 --directory dist

Abrir http://localhost:8080/. A montagem recusa substituir uma pasta dist existente.

## SCORM e validação

O ZIP pode ser importado como SCORM 1.2. Registra progresso, tempo, decisões da emergência e conclusão após a chegada ao ponto de encontro e confirmação da leitura final. A retomada preserva equipamentos, posição e etapa; a emergência reinicia suas decisões ao retomar.

No HUB, o registro é local ao navegador; não envia notas para um LMS. A chave de progresso da versão 2.0.0 é independente da sequência antiga. Não há migração automática de progresso entre origens ou versões.

Foram conferidos compilação, execução WebGL, caminhada, equipamentos, retomada no PC, toque e orientação em emulação móvel e protocolo SCORM com API de teste. A aprovação ainda exige percorrer as missões em smartphone físico e validar o pacote no LMS de destino. Não há desempenho medido em aparelho físico.

## Direitos e hospedagem

Os créditos e avisos aplicáveis acompanham o pacote e o menu Sobre. A publicação compilada não concede licença de redistribuição dos ativos de terceiros.

O site é público e destinado a demonstração, sem pagamentos ou autenticação de alunos. Monitorar armazenamento e tráfego antes de ampliar a distribuição. Referência: [limites do GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/github-pages-limits).

## Versão compacta

A versão 2.0.0 permanece intacta em jogar/nr13/. A compacta abre em jogar/nr13-compacto/, com progresso independente, manifesto game-release-compact.json e release nr13-compacto-v2.1.1. A publicação do Pages baixa e verifica os dois pacotes; nenhuma versão substitui a outra.

Na compacta, texturas de cenário têm limites próprios por perfil; placas, manômetros, menus e logotipos são protegidos. O mapa de acabamento da pele é reduzido e comprimido a partir do original. Malhas estáticas usam compressão de armazenamento, sem alteração de topologia, rig ou posicionamento. Recursos exclusivos do editor ficam fora do pacote. O personagem mantém quatro pesos por vértice. Todos os canais de material utilizados permanecem presentes.

A cena original e os binários da versão atual não foram alterados. A avaliação de carregamento é feita com navegador novo e rede simulada; não equivale a medição em smartphone físico.

Na versão compacta, Andar rápido fica à direita; Interagir fica ao lado do controle de caminhada. O botão móvel Pular foi removido e o eixo vertical do toque foi corrigido. Toque alterna a caminhada rápida; segurar mantém o sprint.

### Revisão 2.1.1
Captura do mouse no PC com recuperação por clique após perda de foco; lente dos instrumentos com mistura alfa coerente; ronda com trajetos encurtados após verificar piso e passagem; orientação ao passar pelas setas; pulsos nas bordas dos comandos de progresso. Textos não recebem escala animada. O progresso compacto mantém a chave da 2.1.0 para permitir retomada, sem apagar a sessão anterior.

## Super West · Patrulha dos EPIs

Demo Unity WebGL 2 com seleção de computador e celular em [Jogar Super West](public/jogar/super-west/index.html). O SCORM 1.2 vem da release `super-west-v2.10.0`. Ao coletar o Certificado West, saldos positivos são multiplicados por 22. Com zero ou saldo negativo, a pontuação passa para 1.

O percurso tem oito paisagens ilustradas. A Igreja de Sant’Anna em Macaé, o Pão de Açúcar no Rio, a Terceira Ponte em Vitória, a Fazenda Colubandê em São Gonçalo, a Ponte Barcelos Martins em Campos, a Praça da Baleia em Rio das Ostras, o Museu do Café em Santos e a Fortaleza de São Miguel em Luanda orientam o voo entre portos e embarcações de apoio offshore.

### Ranking compartilhado do Super West

O serviço em `ranking/server.py` recebe os nomes e placares enviados pelo jogo sem login. Ele mantém os dez melhores em SQLite e preserva a maior pontuação de cada nome. O cliente consulta o ranking a cada três segundos enquanto a abertura ou o ranking estiver visível. Placares anteriores guardados no navegador continuam locais.

Em um servidor com Python 3.11 ou superior, execute `python ranking/server.py --db /caminho/persistente/super-west.sqlite` sob o gerenciador de serviços do host. Encaminhe a rota pública HTTPS `/ranking` ao serviço em `127.0.0.1:8787`. O diretório do banco deve admitir gravação e persistir entre reinicializações. Para servir o jogo em outro domínio, defina a origem dele com `--origin`.

No repositório, configure a variável de Actions `SUPER_WEST_RANKING_URL` com o endereço HTTPS completo da rota e execute o workflow de Pages. Sem essa configuração, o Game Hub mantém o ranking local. O pacote SCORM offline também usa o ranking local.
