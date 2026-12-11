# West Prime Game HUB

O catálogo reúne Super West — Patrulha dos EPIs e Cabra Macho na Estrada.

[Catálogo público](https://rogerioesandrade.github.io/west-prime-game-hub/)

## Publicação e prévia local

O workflow de Pages monta o site a partir de `public/`, confere os pacotes de Super West com seus manifestos e gera os arquivos de atualização Android. O Cabra Macho está em `public/testes/cabra-macho/`. Os pacotes históricos do NR-13 estão nas GitHub Releases.

    python scripts/build.py --super-west-zip caminho/atual.zip --last-live-zip caminho/anterior.zip
    python scripts/validate.py
    python -m http.server 8080 --directory dist

## Direitos e hospedagem

Os créditos e avisos aplicáveis acompanham o pacote e o menu Sobre. A publicação compilada não concede licença de redistribuição dos ativos de terceiros.

O site é público e destinado a demonstração, sem pagamentos ou autenticação de alunos. Monitorar armazenamento e tráfego antes de ampliar a distribuição. Referência: [limites do GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/github-pages-limits).

## Super West · Patrulha dos EPIs

Demo Unity WebGL 2 com seleção de computador e celular em [Jogar Super West](public/jogar/super-west/index.html). O SCORM 1.2 vem da release `super-west-v2.10.0`. Ao coletar o Certificado West, saldos positivos são multiplicados por 22. Com zero ou saldo negativo, a pontuação passa para 1.

O percurso tem oito paisagens ilustradas. A Igreja de Sant’Anna em Macaé, o Pão de Açúcar no Rio, a Terceira Ponte em Vitória, a Fazenda Colubandê em São Gonçalo, a Ponte Barcelos Martins em Campos, a Praça da Baleia em Rio das Ostras, o Museu do Café em Santos e a Fortaleza de São Miguel em Luanda orientam o voo entre portos e embarcações de apoio offshore.

### Ranking compartilhado do Super West

O serviço em `ranking/server.py` recebe os nomes e placares enviados pelo jogo sem login. Ele mantém os dez melhores em SQLite e preserva a maior pontuação de cada nome. O cliente consulta o ranking a cada três segundos enquanto a abertura ou o ranking estiver visível. Placares anteriores guardados no navegador continuam locais.

Em um servidor com Python 3.11 ou superior, execute `python ranking/server.py --db /caminho/persistente/super-west.sqlite` sob o gerenciador de serviços do host. Encaminhe a rota pública HTTPS `/ranking` ao serviço em `127.0.0.1:8787`. O diretório do banco deve admitir gravação e persistir entre reinicializações. Para servir o jogo em outro domínio, defina a origem dele com `--origin`.

No repositório, configure a variável de Actions `SUPER_WEST_RANKING_URL` com o endereço HTTPS completo da rota e execute o workflow de Pages. Sem essa configuração, o Game Hub mantém o ranking local. O pacote SCORM offline também usa o ranking local.
