#!/usr/bin/env python3
"""Erzeugt die Wortlisten der App aus den amtlichen PDFs (LehrplanPLUS Bayern).

Aufruf:  python3 tools/wortlisten.py <5_Grundwortschatz 1_2.pdf> <6_Grundwortschatz 3_4.pdf>
Benötigt pdftotext (Paket poppler-utils). Jede Wortform wird ein eigenes Wort ("Apfel – Äpfel" = zwei Wörter),
doppelte Nennungen innerhalb einer Liste entfallen.
"""
import re
import subprocess
import sys
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "app/src/main/assets"
# Überschriften ohne Doppelpunkt (alles bis zu einem Doppelpunkt wird ohnehin entfernt)
HEADINGS = re.compile(
    r"^(Nutzung de|Wörter,? |Verbindung |Verschiedenheit |Schreibungen, |Silbenaufbau |Flexions- |Flektierte |"
    r"Umlautung und |regelhafte |nicht-regelhafte |Seite \d|Ergänzende |niert$|ten$|\d$|und 2: )"
)


def words(pdf: str) -> list[str]:
    text = subprocess.run(["pdftotext", "-layout", pdf, "-"], check=True, capture_output=True, text=True).stdout
    text = text[text.index("Nutzung des phonologischen"):]
    text = text.split("Hier sind sowohl Schreibungen")[0]  # Fußnote am Ende von Liste 1/2
    joined = ""
    for line in map(str.strip, text.replace("\f", "\n").splitlines()):
        line = re.sub(r"^.*:(\s+|$)", "", line) if not line.startswith("und 2:") else ""
        if not line or HEADINGS.match(line):
            continue
        if joined.endswith("-"):  # Trennung am Zeilenende
            joined = joined[:-1] + line
        elif joined.endswith(("–", ",")) or line.startswith("–"):
            joined += " " + line
        else:
            joined += ", " + line
    result = []
    for part in re.split(r"[,–]", joined):
        word = part.strip().rstrip("12")
        if word and word not in result:
            result.append(word)
    bad = [w for w in result if not re.fullmatch(r"[A-Za-zÄÖÜäöüß]+", w)]
    if bad:
        sys.exit(f"Unerwartete Einträge in {pdf}: {bad}")
    return result


for pdf, name in zip(sys.argv[1:3], ("grundwortschatz_1_2.txt", "grundwortschatz_3_4.txt")):
    found = words(pdf)
    (ASSETS / name).write_text("\n".join(found) + "\n", encoding="utf-8")
    print(f"{name}: {len(found)} Wörter")
