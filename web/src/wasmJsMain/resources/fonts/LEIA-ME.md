# Fontes da versão web

O Compose na web não usa as fontes do iPhone, então emojis e alguns símbolos (→, ≈, ✕…)
apareceriam como quadradinhos. Estes arquivos são recortes pequenos das fontes Noto
(licença SIL Open Font License 1.1, https://openfontlicense.org) só com os caracteres que o app usa hoje:

- `emoji.ttf`: Noto Color Emoji (cores em COLRv1), ~32 KB.
- `symbols-*.ttf`: Noto Sans Symbols 2 e Noto Sans Math.

Se uma tela nova usar outro emoji, ele aparece como quadradinho na web até entrar aqui.
Para refazer: `python3 web/tools/subset_fonts.py` (instruções no próprio arquivo).
