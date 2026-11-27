"""Extrae el seed del ProyectoRepository.kt de la app y lo escribe como JSON."""
# Uso (desde la raíz del repo):
#   python backend/ms-catalogo/scripts/gen_seed.py app/src/main/java/cl/uc/cimuce/data/repository/ProyectoRepository.kt backend/ms-catalogo/src/main/resources/seed/catalogo-seed.json
import json
import re
import sys

src_path, out_path = sys.argv[1], sys.argv[2]
src = open(src_path, encoding="utf-8").read()

AREAS = {
    "INGENIERIA_ESTRUCTURAL": "Ingeniería Estructural",
    "CONSTRUCCION_INDUSTRIALIZADA": "Construcción Industrializada",
    "SUSTENTABILIDAD": "Sustentabilidad",
    "NORMALIZACION": "Normalización",
}
ESTADOS = {"EN_CURSO": "En curso", "FINALIZADO": "Finalizado", "PUBLICADO": "Publicado"}
TOKEN = re.compile(r'"((?:[^"\\]|\\.)*)"|(\+)|(listOf\([^)]*\))|([A-Za-z_][A-Za-z0-9_]*)|(\d+)|(,)')


def block(text, start):
    """Devuelve el contenido entre el paréntesis que abre en start y su cierre."""
    depth, i, in_str = 0, start, False
    while True:
        c = text[i]
        if in_str:
            if c == "\\":
                i += 1
            elif c == '"':
                in_str = False
        elif c == '"':
            in_str = True
        elif c == "(":
            depth += 1
        elif c == ")":
            depth -= 1
            if depth == 0:
                return text[start + 1:i]
        i += 1


def args(body):
    """Separa argumentos de nivel superior, concatenando literales unidos con +."""
    out, cur = [], []
    for m in TOKEN.finditer(body):
        s, plus, lst, ident, num, comma = m.groups()
        if comma:
            out.append(cur)
            cur = []
        elif s is not None:
            cur.append(("s", s))
        elif lst:
            cur.append(("l", re.findall(r"[A-Z_]+", lst[len("listOf("):-1])))
        elif ident:
            cur.append(("i", ident))
        elif num:
            cur.append(("n", int(num)))
    if cur:
        out.append(cur)
    vals = []
    for a in out:
        if all(k == "s" for k, _ in a):
            vals.append("".join(v for _, v in a))
        else:
            vals.append(a[0][1])
    return vals


items_src = src[src.index("private val items = listOf("):src.index("private val integrantes")]
proyectos = []
for m in re.finditer(r"\bitem\(", items_src):
    a = args(block(items_src, m.end() - 1))
    pid, tipo, titulo, area, ano, estado, breve, det, perfiles = a
    proyectos.append({
        "idProyecto": pid, "titulo": titulo, "descripcionBreve": breve, "descripcionDetallada": det,
        "tipoContenido": tipo, "areaTematica": AREAS[area], "anoEjecucion": ano,
        "estadoProyecto": ESTADOS[estado], "imagenKey": f"img_madera_{(pid - 1) % 6 + 1}",
        "perfilesAfines": perfiles,
    })

integrantes = []
int_src = src[src.index("private val integrantes"):src.index("private val equipos")]
for m in re.finditer(r"Integrante\(", int_src):
    a = args(block(int_src, m.end() - 1))
    integrantes.append({"idIntegrante": a[0], "nombreCompleto": a[1], "nombreCorto": a[2],
                        "rolCargo": a[3], "organizacionAsociada": a[4]})

eq_src = src[src.index("private val equipos"):src.index("private val relaciones")]
relaciones, rid = [], 1
for m in re.finditer(r"(\d+) to listOf\(([\d, ]+)\)", eq_src):
    for i in [int(x) for x in m.group(2).split(",")]:
        relaciones.append({"idRelacion": rid, "idProyecto": int(m.group(1)), "idIntegrante": i})
        rid += 1

novedades = []
nov_src = src[src.index("private val novedades"):src.index("fun getTodos")]
for m in re.finditer(r"Novedad\(", nov_src):
    body = block(nov_src, m.end() - 1)
    img = int(re.search(r"imagenPara\((\d+)\)", body).group(1))
    a = args(body[:body.index("imagenPara")])
    novedades.append({"idNovedad": a[0], "titulo": a[1], "resumen": a[2], "fecha": a[3],
                      "imagenKey": f"img_madera_{(img - 1) % 6 + 1}"})

seed = {"proyectos": proyectos, "integrantes": integrantes, "relaciones": relaciones, "novedades": novedades}
json.dump(seed, open(out_path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print(len(proyectos), len(integrantes), len(relaciones), len(novedades))
