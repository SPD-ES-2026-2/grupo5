#!/usr/bin/env python3
"""Gera os PDFs dos relatórios a partir das fontes do repositório.

Uso: python3 docs/relatorios/fonte/gerar.py

- docs/relatorios/*.md            -> docs/relatorios/pdf/relatorio-<Nome>.pdf
- fonte/relatorio-tecnico.html    -> docs/relatorio-tecnico-do-sistema.pdf

Precisa do Google Chrome (ou Chromium) e do pdftotext (poppler-utils).
"""
import html
import pathlib
import re
import shutil
import subprocess
import tempfile

FONTE = pathlib.Path(__file__).resolve().parent
RELATORIOS = FONTE.parent
DOCS = RELATORIOS.parent
REPO = "https://github.com/SPD-ES-2026-2/grupo5/blob/main/"

PDFS = {
    "thiago-telho.md": "relatorio-Thiago.pdf",
    "victor-montebello.md": "relatorio-Victor.pdf",
    "osmario-santos-lima-filho.md": "relatorio-Osmario.pdf",
    "gustavo-luquetti.md": "relatorio-Gustavo.pdf",
}

CSS = """
@page { size: A4; margin: 24mm 24mm 22mm 24mm;
  @bottom-left { content: "Relatório de Contribuição"; font: 8.5pt "Noto Sans", sans-serif; color: #8a8a8a; }
  @bottom-right { content: counter(page); font: 8.5pt "Noto Sans", sans-serif; color: #8a8a8a; } }
html { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
body { margin: 0; font: 10.5pt/1.6 "Noto Sans", "DejaVu Sans", sans-serif; color: #1c1c1c; }
h1 { font-size: 25pt; margin: 0 0 9mm; }
h2 { font-size: 10.5pt; margin: 4mm 0 2mm; break-after: avoid; }
p { margin: 0 0 3mm; }
a { color: inherit; text-decoration: underline; text-underline-offset: 2px; }
code { font: 8.6pt "DejaVu Sans Mono", monospace; color: #c2412d; background: #f3f1ee; padding: .3mm 1.2mm; border-radius: .8mm; white-space: nowrap; }
"""


def chrome():
    for nome in ("google-chrome", "chromium", "chromium-browser"):
        if shutil.which(nome):
            return nome
    raise SystemExit("Chrome ou Chromium não encontrado.")


def imprimir(pagina: str, destino: pathlib.Path):
    with tempfile.TemporaryDirectory() as pasta:
        arquivo = pathlib.Path(pasta) / "pagina.html"
        arquivo.write_text(pagina, encoding="utf-8")
        subprocess.run(
            [chrome(), "--headless", "--disable-gpu", "--no-pdf-header-footer",
             f"--user-data-dir={pasta}/perfil", f"--print-to-pdf={destino}", arquivo.as_uri()],
            check=True, capture_output=True)


def destino_do_link(url: str, base: pathlib.Path) -> str:
    if url.startswith("http"):
        return url
    caminho, _, ancora = url.partition("#")
    relativo = (base / caminho).resolve().relative_to(DOCS.parent)
    return REPO + str(relativo) + ("#" + ancora if ancora else "")


def linha_para_html(texto: str, base: pathlib.Path) -> str:
    texto = html.escape(texto, quote=False)
    texto = re.sub(r"`([^`]+)`", r"<code>\1</code>", texto)
    texto = re.sub(r"\[([^\]]+)\]\(([^)]+)\)",
                   lambda m: f'<a href="{destino_do_link(m.group(2), base)}">{m.group(1)}</a>', texto)
    texto = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", texto)
    return re.sub(r"\*([^*]+)\*", r"<em>\1</em>", texto)


def markdown_para_html(md: pathlib.Path) -> str:
    partes = []
    for bloco in md.read_text(encoding="utf-8").split("\n\n"):
        bloco = bloco.strip()
        if not bloco:
            continue
        if bloco.startswith("## "):
            partes.append(f"<h2>{linha_para_html(bloco[3:], md.parent)}</h2>")
        elif bloco.startswith("# "):
            partes.append(f"<h1>{linha_para_html(bloco[2:], md.parent)}</h1>")
        else:
            partes.append(f"<p>{linha_para_html(bloco, md.parent)}</p>")
    return ('<!DOCTYPE html><html lang="pt-BR"><head><meta charset="utf-8">'
            f"<title>Relatório de Contribuição</title><style>{CSS}</style></head>"
            f"<body>{''.join(partes)}</body></html>")


def pagina_de_cada_secao(pdf: pathlib.Path) -> dict:
    texto = subprocess.run(["pdftotext", "-layout", str(pdf), "-"],
                           check=True, capture_output=True, text=True).stdout
    paginas = {}
    for numero, pagina in enumerate(texto.split("\f"), start=1):
        for secao in re.findall(r"^\s*(\d)\s{1,3}[A-ZÁÉÍÓÚ]", pagina, flags=re.M):
            paginas.setdefault(secao, numero)
    return paginas


def main():
    (RELATORIOS / "pdf").mkdir(exist_ok=True)
    for md, pdf in PDFS.items():
        imprimir(markdown_para_html(RELATORIOS / md), RELATORIOS / "pdf" / pdf)
        print("gerado", pdf)

    tecnico = (FONTE / "relatorio-tecnico.html").read_text(encoding="utf-8")
    destino = DOCS / "relatorio-tecnico-do-sistema.pdf"
    imprimir(re.sub(r"\{\{p\d\}\}", "0", tecnico), destino)
    paginas = pagina_de_cada_secao(destino)
    imprimir(re.sub(r"\{\{p(\d)\}\}", lambda m: str(paginas[m.group(1)]), tecnico), destino)
    print("gerado", destino.name, paginas)


if __name__ == "__main__":
    main()
