"""Genera la colección y el environment de Postman de CIM UC Explora (formato v2.1).

Uso (desde la raíz del repo):  python backend/postman/generar_coleccion.py
Escribe CIMUCE.postman_collection.json y CIMUCE.postman_environment.json junto a este script (UTF-8).
Cada request lleva un test de status esperado; POST /solicitudes guarda {{idSolicitud}} para GET/PUT/PATCH/DELETE.
La carpeta "Idempotencia" genera un {{idCliente}} nuevo en cada corrida y repite el POST: 201 y luego 200 con el mismo id.
"""
import json
from pathlib import Path

AQUI = Path(__file__).parent
C = "{{baseUrlCatalogo}}/api/v1"
V = "{{baseUrlVinculacion}}/api/v1"
D = "{{dispositivoId}}"


def test(status, guardar=None, extra=None):
    lineas = [f'pm.test("Status {status}", function () {{ pm.response.to.have.status({status}); }});']
    if status >= 400:
        lineas.append('pm.test("Error con formato uniforme", function () { '
                      'const j = pm.response.json(); '
                      'pm.expect(j).to.include.all.keys("timestamp", "status", "error", "mensaje", "campos"); });')
    for var, campo in (guardar or {}).items():
        lineas.append(f'pm.collectionVariables.set("{var}", pm.response.json().{campo});')
    lineas.extend(extra or [])
    return [{"listen": "test", "script": {"type": "text/javascript", "exec": lineas}}]


def req(nombre, metodo, url, status, cuerpo=None, guardar=None, extra=None, descripcion=None):
    request = {"method": metodo, "header": [], "url": url}
    if cuerpo is not None:
        request["header"].append({"key": "Content-Type", "value": "application/json; charset=utf-8"})
        request["body"] = {"mode": "raw", "raw": json.dumps(cuerpo, ensure_ascii=False, indent=2),
                           "options": {"raw": {"language": "json"}}}
    if descripcion:
        request["description"] = descripcion
    return {"name": nombre, "event": test(status, guardar, extra), "request": request}


PROYECTO = {
    "titulo": "Pasarela Peatonal Prefabricada en Madera Laminada",
    "descripcionBreve": "Prototipo de pasarela modular para parques urbanos.",
    "descripcionDetallada": "Proyecto sintético de demostración: diseño, fabricación en planta y montaje "
                            "de una pasarela de madera laminada con uniones mecánicas.",
    "tipoContenido": "PROYECTO",
    "areaTematica": "Construcción Industrializada",
    "anoEjecucion": 2026,
    "estadoProyecto": "En curso",
    "imagenKey": "img_madera_5",
    "perfilesAfines": ["EMPRESA", "SECTOR_PUBLICO"],
}
SOLICITUD = {
    "nombre": "Camila Fuentes Ñúñez",
    "organizacion": "Constructora Ñuble Sur",
    "email": "camila.fuentes@ejemplo.cl",
    "perfil": "EMPRESA",
    "mensaje": "Nos interesa conocer los ensayos de uniones mecánicas para CLT en zonas sísmicas.",
    "idProyecto": 1,
    "dispositivoId": D,
}

catalogo = [
    req("Health ms-catalogo", "GET", "{{baseUrlCatalogo}}/actuator/health", 200),
    req("Listar catálogo completo", "GET", f"{C}/proyectos", 200,
        extra=['pm.test("26 ítems del seed (o más)", function () { pm.expect(pm.response.json().length).to.be.at.least(26); });']),
    req("Filtrar por tipo", "GET", f"{C}/proyectos?tipo=PROYECTO", 200),
    req("Filtrar por área (sin tildes)", "GET", f"{C}/proyectos?area=ingenieria estructural", 200),
    req("Buscar texto (sin tildes ni mayúsculas)", "GET", f"{C}/proyectos?q=SISMICA", 200),
    req("Filtros combinados", "GET", f"{C}/proyectos?tipo=PUBLICACION&area=Sustentabilidad&q=carbono", 200),
    req("Obtener proyecto 1", "GET", f"{C}/proyectos/1", 200),
    req("Integrantes del proyecto 1", "GET", f"{C}/proyectos/1/integrantes", 200),
    req("Recomendados para EMPRESA", "GET", f"{C}/proyectos/recomendados?perfil=EMPRESA", 200),
    req("Resolver QR CIMUC-P-001", "GET", f"{C}/proyectos/qr/CIMUC-P-001", 200),
    req("Listar integrantes", "GET", f"{C}/integrantes", 200),
    req("Obtener integrante 1", "GET", f"{C}/integrantes/1", 200),
    req("Proyectos del integrante 1", "GET", f"{C}/integrantes/1/proyectos", 200),
    req("Relaciones proyecto-integrante (todas, con orden)", "GET", f"{C}/proyectos-integrantes", 200,
        extra=['pm.test("Trae idProyecto, idIntegrante y orden", function () { '
               'pm.expect(pm.response.json()[0]).to.include.all.keys("idProyecto", "idIntegrante", "orden"); });']),
    req("Listar novedades", "GET", f"{C}/novedades", 200),
    req("Crear proyecto", "POST", f"{C}/proyectos", 201, PROYECTO, guardar={"idProyectoCreado": "idProyecto"},
        extra=['pm.test("Header Location", function () { pm.response.to.have.header("Location"); });']),
    req("Actualizar proyecto creado", "PUT", f"{C}/proyectos/{{{{idProyectoCreado}}}}", 200,
        {**PROYECTO, "estadoProyecto": "Finalizado"}),
    req("Eliminar proyecto creado", "DELETE", f"{C}/proyectos/{{{{idProyectoCreado}}}}", 204),
]

solicitudes = [
    req("Crear solicitud", "POST", f"{V}/solicitudes", 201, SOLICITUD, guardar={"idSolicitud": "idSolicitud"},
        extra=['pm.test("Estado inicial PENDIENTE", function () { pm.expect(pm.response.json().estado).to.eql("PENDIENTE"); });',
               'pm.test("Header Location", function () { pm.response.to.have.header("Location"); });']),
    req("Listar solicitudes del dispositivo", "GET", f"{V}/solicitudes?dispositivoId={D}", 200),
    req("Obtener solicitud", "GET", f"{V}/solicitudes/{{{{idSolicitud}}}}", 200),
    req("Editar solicitud", "PUT", f"{V}/solicitudes/{{{{idSolicitud}}}}", 200,
        {**SOLICITUD, "mensaje": "Además, quisiéramos agendar una visita al laboratorio de ensayos."}),
    req("Cambiar estado a EN_REVISION", "PATCH", f"{V}/solicitudes/{{{{idSolicitud}}}}/estado", 200, {"estado": "EN_REVISION"}),
    req("Cambiar estado a RESPONDIDA", "PATCH", f"{V}/solicitudes/{{{{idSolicitud}}}}/estado", 200, {"estado": "RESPONDIDA"}),
    req("Editar solicitud RESPONDIDA (409)", "PUT", f"{V}/solicitudes/{{{{idSolicitud}}}}", 409, SOLICITUD),
    req("Eliminar solicitud", "DELETE", f"{V}/solicitudes/{{{{idSolicitud}}}}", 204),
    req("Obtener solicitud eliminada (404)", "GET", f"{V}/solicitudes/{{{{idSolicitud}}}}", 404),
]

SOLICITUD_IDEMPOTENTE = {**SOLICITUD, "idProyecto": None, "idCliente": "{{idCliente}}",
                         "mensaje": "Solicitud enviada dos veces con la misma clave de idempotencia (reintento tras timeout)."}
del SOLICITUD_IDEMPOTENTE["idProyecto"]
crear_idempotente = req(
    "Crear solicitud con idCliente (201)", "POST", f"{V}/solicitudes", 201, SOLICITUD_IDEMPOTENTE,
    guardar={"idSolicitudIdempotente": "idSolicitud"},
    extra=['pm.test("Devuelve el idCliente enviado", function () { '
           'pm.expect(pm.response.json().idCliente).to.eql(pm.collectionVariables.get("idCliente")); });'],
    descripcion="La app genera un UUID por solicitud al crearla en Room y lo envía en cada POST.")
# Clave nueva en cada corrida, para que la colección se pueda repetir.
crear_idempotente["event"].append({"listen": "prerequest", "script": {"type": "text/javascript", "exec": [
    'pm.collectionVariables.set("idCliente", pm.variables.replaceIn("{{$guid}}"));']}})
idempotencia = [
    crear_idempotente,
    req("Repetir el mismo POST (200, sin duplicar)", "POST", f"{V}/solicitudes", 200, SOLICITUD_IDEMPOTENTE,
        extra=['pm.test("Es la misma solicitud", function () { '
               'pm.expect(pm.response.json().idSolicitud).to.eql(pm.collectionVariables.get("idSolicitudIdempotente")); });',
               'pm.test("Sin Location (no se creó nada)", function () { pm.response.to.not.have.header("Location"); });'],
        descripcion="Simula el reintento de la app después de un timeout: el servidor ya la había guardado."),
    req("Listar: una sola con ese idCliente", "GET", f"{V}/solicitudes?dispositivoId={D}", 200,
        extra=['pm.test("Una sola solicitud con la clave", function () { '
               'const c = pm.collectionVariables.get("idCliente"); '
               'pm.expect(pm.response.json().filter(s => s.idCliente === c).length).to.eql(1); });']),
    req("Eliminar la solicitud idempotente", "DELETE", f"{V}/solicitudes/{{{{idSolicitudIdempotente}}}}", 204),
]

favoritos = [
    req("Agregar favorito", "POST", f"{V}/favoritos", 201, {"dispositivoId": D, "idProyecto": 3}),
    req("Agregar favorito duplicado (409)", "POST", f"{V}/favoritos", 409, {"dispositivoId": D, "idProyecto": 3}),
    req("Listar favoritos del dispositivo", "GET", f"{V}/favoritos?dispositivoId={D}", 200),
    req("Consultar un favorito", "GET", f"{V}/favoritos/{D}/3", 200),
    req("Quitar favorito", "DELETE", f"{V}/favoritos/{D}/3", 204),
    req("Quitar favorito inexistente (404)", "DELETE", f"{V}/favoritos/{D}/3", 404),
]

escaneos = [
    req("Registrar escaneo CIMUC-P-002", "POST", f"{V}/escaneos", 201, {"dispositivoId": D, "codigoQr": "CIMUC-P-002"},
        guardar={"idEscaneo": "idEscaneo"},
        extra=['pm.test("Resuelve el proyecto 2", function () { pm.expect(pm.response.json().idProyecto).to.eql(2); });']),
    req("Repetir escaneo (favorito idempotente)", "POST", f"{V}/escaneos", 201, {"dispositivoId": D, "codigoQr": "cimuc-p-002"},
        extra=['pm.test("No duplica el favorito", function () { pm.expect(pm.response.json().favoritoCreado).to.eql(false); });']),
    req("Historial de escaneos", "GET", f"{V}/escaneos?dispositivoId={D}", 200),
    req("Obtener escaneo", "GET", f"{V}/escaneos/{{{{idEscaneo}}}}", 200),
    req("Limpieza: quitar el favorito creado por el escaneo", "DELETE", f"{V}/favoritos/{D}/2", 204,
        descripcion="Deja la colección re-ejecutable con el mismo dispositivoId."),
]

errores = [
    req("Catálogo: proyecto inexistente (404)", "GET", f"{C}/proyectos/999", 404),
    req("Catálogo: tipo inválido (400)", "GET", f"{C}/proyectos?tipo=NOTICIA", 400),
    req("Catálogo: QR inexistente (404)", "GET", f"{C}/proyectos/qr/CIMUC-P-999", 404),
    req("Catálogo: recomendados sin perfil (400)", "GET", f"{C}/proyectos/recomendados", 400),
    req("Catálogo: crear proyecto inválido (400)", "POST", f"{C}/proyectos", 400,
        {"titulo": "", "tipoContenido": "NOTICIA", "areaTematica": "Astronomía", "anoEjecucion": 1800,
         "estadoProyecto": "Cancelado", "imagenKey": "IMG MADERA", "perfilesAfines": []}),
    req("Catálogo: QR duplicado (409)", "POST", f"{C}/proyectos", 409, {**PROYECTO, "codigoQr": "CIMUC-P-001"}),
    req("Solicitud inválida (400)", "POST", f"{V}/solicitudes", 400,
        {"nombre": "A", "organizacion": "", "email": "no-es-email", "perfil": "ESTUDIANTE",
         "mensaje": "corto", "estado": "CERRADA", "dispositivoId": "123"}),
    req("Solicitud con proyecto inexistente (404)", "POST", f"{V}/solicitudes", 404, {**SOLICITUD, "idProyecto": 999}),
    req("Solicitudes sin dispositivoId (400)", "GET", f"{V}/solicitudes", 400),
    req("Solicitud con idCliente no UUID (400)", "POST", f"{V}/solicitudes", 400, {**SOLICITUD, "idCliente": "abc"},
        extra=['pm.test("Error en el campo idCliente", function () { pm.expect(pm.response.json().campos).to.have.property("idCliente"); });']),
    req("Solicitudes con dispositivoId no UUID (400)", "GET", f"{V}/solicitudes?dispositivoId=abc", 400),
    req("Estado de solicitud inválido (400)", "PATCH", f"{V}/solicitudes/1/estado", 400, {"estado": "ARCHIVADA"}),
    req("Favorito de proyecto inexistente (404)", "POST", f"{V}/favoritos", 404, {"dispositivoId": D, "idProyecto": 999}),
    req("Escaneo con QR inexistente (404)", "POST", f"{V}/escaneos", 404, {"dispositivoId": D, "codigoQr": "CIMUC-P-999"}),
    req("Escaneo con formato de QR inválido (400)", "POST", f"{V}/escaneos", 400,
        {"dispositivoId": D, "codigoQr": "https://qr.falso/abc"}),
]

coleccion = {
    "info": {
        "name": "CIM UC Explora - Microservicios",
        "description": "ms-catalogo (8081) y ms-vinculacion (8082). Datos sintéticos (NF3). "
                       "Seleccionar el environment 'CIMUCE local' y ejecutar las carpetas en orden.",
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "item": [
        {"name": "Catálogo", "item": catalogo},
        {"name": "Solicitudes", "item": solicitudes},
        {"name": "Idempotencia", "item": idempotencia},
        {"name": "Favoritos", "item": favoritos},
        {"name": "Escaneos", "item": escaneos},
        {"name": "Errores de validación", "item": errores},
    ],
    "variable": [
        {"key": "idSolicitud", "value": ""},
        {"key": "idProyectoCreado", "value": ""},
        {"key": "idEscaneo", "value": ""},
        {"key": "idCliente", "value": ""},
        {"key": "idSolicitudIdempotente", "value": ""},
    ],
}

environment = {
    "name": "CIMUCE local",
    "values": [
        {"key": "baseUrlCatalogo", "value": "http://localhost:8081", "type": "default", "enabled": True},
        {"key": "baseUrlVinculacion", "value": "http://localhost:8082", "type": "default", "enabled": True},
        {"key": "dispositivoId", "value": "3f2b8c1e-9a4d-4e7b-8c21-5d6f7a8b9c0d", "type": "default", "enabled": True},
    ],
    "_postman_variable_scope": "environment",
}

for nombre, datos in (("CIMUCE.postman_collection.json", coleccion), ("CIMUCE.postman_environment.json", environment)):
    (AQUI / nombre).write_text(json.dumps(datos, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
total = sum(len(c["item"]) for c in coleccion["item"])
print(f"{total} requests en {len(coleccion['item'])} carpetas")
