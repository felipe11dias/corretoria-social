"""Coleta as evidências da Fase 2 contra a API em execução.

Cobre cada par (endpoint, retorno) declarado no OpenAPI, exceto os da matriz da Fase 1, e falha
se algum ficar sem cenário. Exige banco recém-criado, com os usuários de demonstração:

    python docs/evidencias/fase-2/coletar.py

Usa só a biblioteca padrão. API_URL e MAILPIT_URL trocam os endereços padrão.
"""
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime
from pathlib import Path

API = os.environ.get("API_URL", "http://localhost:8080")
MAILPIT = os.environ.get("MAILPIT_URL", "http://localhost:8025")
V1 = API + "/api/v1"
OUT = Path(__file__).parent

# Evidenciados na Fase 1 (docs/evidencias/000-resumo.md).
PHASE_1 = {"POST /auth/login", "POST /users", "GET /users", "GET /users/{id}", "PUT /users/{id}",
           "DELETE /users/{id}", "PATCH /users/{id}/password"}

DEFAULT_TYPE = {401: "missing-token", 403: "access-denied", 404: "resource-not-found",
                409: "duplicate-resource"}

GROUPS = {
    "AN": ("anuncios", "Cluster A: anúncios"),
    "BS": ("buscas-salvas", "Cluster B: buscas salvas"),
    "NO": ("notificacoes", "Cluster B: notificações"),
    "PR": ("propostas", "Cluster C: propostas"),
    "SO": ("social", "Cluster D: social"),
    "MO": ("moderacao", "Cluster E: moderação"),
    "AP": ("apoio", "Apoio: doações e ranking"),
    "AS": ("assinaturas", "Assinaturas: destaque do corretor"),
    "SE": ("senha", "Identidade: recuperação de senha e usuário atual"),
}

PNG = bytes.fromhex(
    "89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c4890000000d49444154"
    "789c6360000002000001e221bc330000000049454e44ae426082")

results, transcripts, counters = [], {k: [] for k in GROUPS}, {}
tokens = {}


def http(method, url, body=None, headers=None):
    request = urllib.request.Request(url, data=body, method=method, headers=headers or {})
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status, dict(response.headers), response.read()
    except urllib.error.HTTPError as error:
        return error.code, dict(error.headers), error.read()


def redact(text):
    text = re.sub(r'("(?:\w*[pP]assword|token)"\s*:\s*")[^"]*', r"\1(omitido)", text)
    return re.sub(r"eyJ[\w.\-]+", "(token omitido)", text)


def case(group, title, method, template, expected, who=None, body=None, ids=None, query="",
         type_=None, photo=None, check=None):
    """Executa um cenário, compara status, `type` e efeito, e guarda a transcrição."""
    counters[group] = counters.get(group, 0) + 1
    code = f"{group}{counters[group]:02d}"
    path = template
    for name, value in (ids or {}).items():
        path = path.replace("{" + name + "}", str(value))
    assert "{" not in path, path

    headers, sent, shown = {}, None, "(sem corpo)"
    if who:
        headers["Authorization"] = "Bearer " + tokens[who]
    if photo:
        name, mime, content = photo
        headers["Content-Type"] = "multipart/form-data; boundary=evidencia"
        sent = (f'--evidencia\r\nContent-Disposition: form-data; name="photo"; filename="{name}"'
                f"\r\nContent-Type: {mime}\r\n\r\n").encode() + content + b"\r\n--evidencia--\r\n"
        shown = f"multipart/form-data, parte photo = {name} ({mime}, {len(content)} bytes)"
    elif body is not None:
        headers["Content-Type"] = "application/json"
        sent = json.dumps(body, ensure_ascii=False).encode()
        shown = json.dumps(body, ensure_ascii=False)

    status, response_headers, raw = http(method, V1 + path + query, sent, headers)
    text = raw.decode("utf-8")
    data = json.loads(text) if text else None

    expected_type = type_ or DEFAULT_TYPE.get(expected)
    got_type = data.get("type", "").rsplit("/", 1)[-1] if status >= 400 and data else None
    problems = []
    if status != expected:
        problems.append(f"status {status}")
    if expected >= 400 and got_type != expected_type:
        problems.append(f"type {got_type}, esperado {expected_type}")
    if not problems and check:
        try:
            if not check(data, response_headers):
                problems.append("efeito não confirmado")
        except (KeyError, IndexError, TypeError) as error:
            problems.append(f"efeito não confirmado ({error!r})")

    results.append(dict(code=code, group=group, title=title, endpoint=f"{method} {template}",
                        expected=expected, status=status, type=got_type, problems=problems,
                        checked=bool(check)))
    custom = "".join(f"  {k}: {v}\n" for k, v in response_headers.items()
                     if k.lower().startswith("x-corretoria") or k.lower() == "location")
    pretty = json.dumps(data, ensure_ascii=False, indent=2) if data is not None else "(vazio)"
    transcripts[group].append(
        f"{'=' * 90}\n{code} | {title}\n{'=' * 90}\n\nREQUISIÇÃO\n  {method} {V1}{path}{query}\n"
        f"  Authorization: {'Bearer (token de ' + who + ')' if who else '(ausente)'}\n"
        f"  Corpo: {redact(shown)}\n\nRESPOSTA\n  Status: {status} (esperado: {expected})\n{custom}\n"
        f"{redact(pretty)}\n\n"
        f"RESULTADO: {'divergente: ' + '; '.join(problems) if problems else 'conforme'}"
        f"{' (efeito verificado)' if check and not problems else ''}\n")
    print(("ok  " if not problems else "FALHA"), code, title, problems or "")
    return data or {}


def login(name, user, password):
    _, _, raw = http("POST", V1 + "/auth/login",
                     json.dumps({"login": user, "password": password}).encode(),
                     {"Content-Type": "application/json"})
    tokens[name] = json.loads(raw)["token"]


def me(name):
    _, _, raw = http("GET", V1 + "/users/me", headers={"Authorization": "Bearer " + tokens[name]})
    return json.loads(raw)["id"]


def register(login_, role):
    body = dict(name=login_, email=f"{login_}@corretoria.app", login=login_,
                password="evidencia12345", roles=[role], addresses=[])
    status, _, raw = http("POST", V1 + "/users", json.dumps(body).encode(),
                          {"Content-Type": "application/json"})
    if status != 201:
        sys.exit(f"Cadastro de {login_} devolveu {status}. O banco precisa ser recém-criado.")


def items(data):
    return next(iter((data.get("_embedded") or {"": []}).values()))


def total(data):
    return data["page"]["totalElements"]


def wait_until(condition, seconds=20):
    """O casamento e o e-mail são assíncronos: espera o efeito, sem supor que já ocorreu."""
    deadline = time.time() + seconds
    while time.time() < deadline:
        value = condition()
        if value:
            return value
        time.sleep(0.5)
    return None


def mails(recipient):
    _, _, raw = http("GET", MAILPIT + "/api/v1/messages?limit=200")
    return [m for m in json.loads(raw)["messages"]
            if any(to["Address"] == recipient for to in m["To"])]


def unauthenticated(group, *endpoints):
    """Sem token, a recusa vem antes da rota: um id qualquer basta."""
    for endpoint in endpoints:
        method, template = endpoint.split(" ")
        ids = {n: 1 for n in re.findall(r"{(\w+)}", template)}
        case(group, "Sem token", method, template, 401, ids=ids,
             body={} if method in ("POST", "PUT", "PATCH") else None)


def listing(**changes):
    base = dict(type="PROPERTY", operationType="SALE", title="Apartamento na Aldeota",
                description="Três quartos, nascente.", price=450000, neighborhood="Aldeota",
                city="Fortaleza", state="CE", latitude=-3.7327, longitude=-38.5270,
                property=dict(propertyType="APARTMENT", totalArea=98.5, bedrooms=3, bathrooms=2))
    base.update(changes)
    return base


def vehicle(**changes):
    detail = dict(vehicleType="CAR", brand="Toyota", model="Corolla", color="Prata",
                  manufactureYear=2020, modelYear=2021, mileageKm=45000, fuelType="FLEX",
                  transmission="AUTOMATIC", condition="USED")
    return listing(type="VEHICLE", title="Corolla 2021", price=98000, property=None,
                   vehicle=detail, **changes)


def without(body, *names):
    return {k: v for k, v in body.items() if k not in names}


def listings_cluster(ctx):
    g, realtor = "AN", ctx["realtor"]
    mine = lambda **more: dict(id=ctx["listing"], **more)
    ctx["listing"] = case(g, "Corretor publica imóvel", "POST", "/listings", 201, "corretor", listing(),
                          check=lambda d, h: d["status"] == "ACTIVE" and "Location" in h)["id"]
    ctx["vehicle"] = case(g, "Corretor publica veículo", "POST", "/listings", 201, "corretor", vehicle())["id"]
    case(g, "Campos obrigatórios ausentes", "POST", "/listings", 400, "corretor", {}, type_="validation-error")
    case(g, "Veículo para alugar", "POST", "/listings", 400, "corretor", vehicle(operationType="RENT"),
         type_="invalid-listing")
    case(g, "Detalhamento fora do tipo", "POST", "/listings", 400, "corretor",
         listing(vehicle=vehicle()["vehicle"]), type_="invalid-listing")
    case(g, "Cliente tenta publicar", "POST", "/listings", 403, "cliente", listing())
    case(g, "Administrador tenta publicar", "POST", "/listings", 403, "admin", listing())

    case(g, "Catálogo sem token", "GET", "/listings", 200, check=lambda d, h: total(d) == 2)
    case(g, "Filtros combinados com raio", "GET", "/listings", 200,
         query="?type=PROPERTY&city=fortaleza&maxPrice=500000&minBedrooms=3"
               "&latitude=-3.7327&longitude=-38.5270&radiusKm=5",
         check=lambda d, h: [i["id"] for i in items(d)] == [ctx["listing"]])
    case(g, "Raio que não alcança anúncio algum", "GET", "/listings", 200,
         query="?latitude=-23.55&longitude=-46.63&radiusKm=5", check=lambda d, h: total(d) == 0)
    case(g, "Raio sem coordenada", "GET", "/listings", 400, query="?radiusKm=5", type_="invalid-field-format")
    case(g, "Visitante filtra anúncios pausados", "GET", "/listings", 403, query="?status=PAUSED",
         type_="forbidden-operation")

    case(g, "Visitante abre anúncio ativo", "GET", "/listings/{id}", 200, ids=mine())
    case(g, "Id inexistente", "GET", "/listings/{id}", 404, ids={"id": 999999})

    update = without(listing(title="Apartamento reformado", price=440000), "type")
    case(g, "Dono atualiza", "PUT", "/listings/{id}", 200, "corretor", update, mine(),
         check=lambda d, h: d["title"] == "Apartamento reformado")
    case(g, "Administrador atualiza anúncio alheio", "PUT", "/listings/{id}", 200, "admin", update, mine())
    case(g, "Campos obrigatórios ausentes", "PUT", "/listings/{id}", 400, "corretor", {}, mine(),
         type_="validation-error")
    case(g, "Detalhamento de outro tipo", "PUT", "/listings/{id}", 400, "corretor",
         without(vehicle(), "type"), mine(), type_="invalid-listing")
    case(g, "Outro corretor", "PUT", "/listings/{id}", 403, "corretor2", update, mine())
    case(g, "Id inexistente", "PUT", "/listings/{id}", 404, "admin", update, {"id": 999999})

    photo = ("fachada.png", "image/png", PNG)
    first = case(g, "Dono envia a primeira foto, que vira capa", "POST", "/listings/{id}/photos", 201,
                 "corretor", ids=mine(), photo=photo, check=lambda d, h: d["cover"] is True and d["id"])
    status, _, content = http("GET", first["url"])
    transcripts[g].append(f"VERIFICAÇÃO DE EFEITO\n  GET {first['url']} sem token -> {status}, "
                          f"{len(content)} bytes, idêntico ao enviado: {content == PNG}\n")
    if status != 200 or content != PNG:
        results[-1]["problems"].append("foto não acessível pela URL devolvida")
    second = case(g, "Dono envia a segunda foto", "POST", "/listings/{id}/photos", 201, "corretor",
                  ids=mine(), photo=photo, check=lambda d, h: d["cover"] is False)
    case(g, "Formato não suportado", "POST", "/listings/{id}/photos", 400, "corretor", ids=mine(),
         photo=("nota.txt", "text/plain", b"texto"), type_="invalid-field-format")
    case(g, "Outro corretor", "POST", "/listings/{id}/photos", 403, "corretor2", ids=mine(), photo=photo)
    case(g, "Anúncio inexistente", "POST", "/listings/{id}/photos", 404, "admin", ids={"id": 999999}, photo=photo)

    cover = "/listings/{id}/photos/{photoId}/cover"
    case(g, "Dono troca a capa", "PATCH", cover, 200, "corretor", ids=mine(photoId=second["id"]))
    case(g, "Outro corretor", "PATCH", cover, 403, "corretor2", ids=mine(photoId=second["id"]))
    case(g, "Foto inexistente", "PATCH", cover, 404, "corretor", ids=mine(photoId=999999))
    delete = "/listings/{id}/photos/{photoId}"
    case(g, "Outro corretor", "DELETE", delete, 403, "corretor2", ids=mine(photoId=second["id"]))
    case(g, "Dono remove a capa", "DELETE", delete, 204, "corretor", ids=mine(photoId=second["id"]))
    case(g, "Efeito: a foto restante volta a ser a capa", "GET", "/listings/{id}", 200, ids=mine(),
         check=lambda d, h: [(p["id"], p["cover"]) for p in d["photos"]] == [(first["id"], True)])
    case(g, "Foto inexistente", "DELETE", delete, 404, "corretor", ids=mine(photoId=999999))
    for _ in range(19):
        http("POST", f"{V1}/listings/{ctx['listing']}/photos",
             b'--b\r\nContent-Disposition: form-data; name="photo"; filename="f.png"\r\n'
             b"Content-Type: image/png\r\n\r\n" + PNG + b"\r\n--b--\r\n",
             {"Authorization": "Bearer " + tokens["corretor"],
              "Content-Type": "multipart/form-data; boundary=b"})
    case(g, "21ª foto: limite de 20 por anúncio", "POST", "/listings/{id}/photos", 400, "corretor",
         ids=mine(), photo=photo, type_="invalid-listing")

    status_path, car = "/listings/{id}/status", {"id": ctx["vehicle"]}
    case(g, "Dono pausa", "PATCH", status_path, 200, "corretor", {"status": "PAUSED"}, car,
         check=lambda d, h: d["status"] == "PAUSED")
    case(g, "Efeito: pausado responde 404 ao visitante", "GET", "/listings/{id}", 404, ids=car)
    case(g, "Efeito: pausado abre para o dono", "GET", "/listings/{id}", 200, "corretor", ids=car)
    case(g, "Efeito: pausado some do catálogo", "GET", "/listings", 200, check=lambda d, h: total(d) == 1)
    case(g, "Dono filtra os próprios pausados", "GET", "/listings", 200, "corretor",
         query=f"?status=PAUSED&realtorId={realtor}", check=lambda d, h: total(d) == 1)
    case(g, "Situação ausente", "PATCH", status_path, 400, "corretor", {}, car, type_="validation-error")
    case(g, "Outro corretor", "PATCH", status_path, 403, "corretor2", {"status": "ACTIVE"}, car)
    case(g, "Id inexistente", "PATCH", status_path, 404, "admin", {"status": "ACTIVE"}, {"id": 999999})
    unauthenticated(g, "POST /listings", "PUT /listings/{id}", "PATCH /listings/{id}/status",
                    "POST /listings/{id}/photos", "PATCH " + cover, "DELETE " + delete)


def saved_searches_cluster(ctx):
    g = "BS"
    body = dict(type="PROPERTY", visibility="PUBLIC", title="Procuro apartamento em Fortaleza",
                maxPrice=600000, city="Fortaleza", propertyCriteria=dict(minBedrooms=2))
    ctx["search"] = case(g, "Cliente cria busca pública", "POST", "/saved-searches", 201, "cliente", body)["id"]
    private = case(g, "Cliente cria busca privada", "POST", "/saved-searches", 201, "cliente",
                   dict(body, visibility="PRIVATE", title="Alerta de veículo", type="VEHICLE",
                        propertyCriteria=None, vehicleCriteria=dict(brand="Toyota"), maxPrice=50000))["id"]
    ctx["private_search"] = private
    case(g, "Campos obrigatórios ausentes", "POST", "/saved-searches", 400, "cliente", {}, type_="validation-error")
    case(g, "Critérios de veículo em busca de imóvel", "POST", "/saved-searches", 400, "cliente",
         dict(body, propertyCriteria=None, vehicleCriteria=dict(brand="Toyota")), type_="invalid-saved-search")
    case(g, "Faixa de preço invertida", "POST", "/saved-searches", 400, "cliente",
         dict(body, minPrice=900000), type_="invalid-saved-search")
    case(g, "Corretor tenta criar", "POST", "/saved-searches", 403, "corretor", body)
    case(g, "Cliente lista as próprias", "GET", "/saved-searches", 200, "cliente", check=lambda d, h: total(d) == 2)
    case(g, "Corretor não tem buscas", "GET", "/saved-searches", 403, "corretor")
    case(g, "Vitrine mostra só a pública", "GET", "/saved-searches/public", 200, "corretor",
         check=lambda d, h: [i["id"] for i in items(d)] == [ctx["search"]])

    update = dict(without(body, "type"), active=True, title="Procuro apartamento de 2 quartos")
    path, ids = "/saved-searches/{id}", {"id": ctx["search"]}
    case(g, "Dono atualiza", "PUT", path, 200, "cliente", update, ids, check=lambda d, h: d["title"] == update["title"])
    case(g, "Campos obrigatórios ausentes", "PUT", path, 400, "cliente", {}, ids, type_="validation-error")
    case(g, "Raio sem coordenada", "PUT", path, 400, "cliente", dict(update, radiusKm=5), ids,
         type_="invalid-saved-search")
    case(g, "Outro cliente", "PUT", path, 403, "cliente2", update, ids)
    case(g, "Id inexistente", "PUT", path, 404, "admin", update, {"id": 999999})
    temporary = case(g, "Cliente cria busca para excluir", "POST", "/saved-searches", 201, "cliente",
                     dict(body, visibility="PRIVATE", city="Recife"))["id"]
    case(g, "Outro cliente", "DELETE", path, 403, "cliente2", ids={"id": temporary})
    case(g, "Dono exclui", "DELETE", path, 204, "cliente", ids={"id": temporary})
    case(g, "Efeito: excluída não existe mais", "DELETE", path, 404, "admin", ids={"id": temporary})
    unauthenticated(g, "POST /saved-searches", "GET /saved-searches", "GET /saved-searches/public",
                    "PUT " + path, "DELETE " + path)


def notifications_cluster(ctx):
    g = "NO"
    before = len(mails(ctx["customer_mail"]))
    ctx["match"] = case("AN", "Publica anúncio compatível com a busca salva", "POST", "/listings", 201,
                        "corretor", listing(title="Apartamento compatível", price=500000))["id"]

    def matched():
        _, _, raw = http("GET", V1 + "/notifications", headers={"Authorization": "Bearer " + tokens["cliente"]})
        return [n for n in items(json.loads(raw)) if n["type"] == "SEARCH_MATCH"]
    wait_until(matched)
    data = case(g, "Efeito: anúncio compatível gera aviso ao cliente", "GET", "/notifications", 200, "cliente",
                check=lambda d, h: items(d)[0]["type"] == "SEARCH_MATCH"
                and items(d)[0]["listingId"] == ctx["match"]
                and int(h["X-Corretoria-Unread-Count"]) >= 1)
    mailed = wait_until(lambda: len(mails(ctx["customer_mail"])) > before)
    transcripts[g].append(f"VERIFICAÇÃO DE EFEITO\n  E-mail recebido no Mailpit pelo cliente: {bool(mailed)}\n")
    if not mailed:
        results[-1]["problems"].append("e-mail não recebido")
    ids, path = {"id": items(data)[0]["id"]}, "/notifications/{id}/read"
    case(g, "Administrador tenta marcar aviso alheio", "PATCH", path, 403, "admin", ids=ids)
    case(g, "Destinatário marca como lida", "PATCH", path, 200, "cliente", ids=ids, check=lambda d, h: d["read"] is True)
    case(g, "Id inexistente, recusado como alheio", "PATCH", path, 403, "cliente", ids={"id": 999999})
    case(g, "Marca todas como lidas", "PATCH", "/notifications/read", 204, "cliente")
    case(g, "Efeito: contador zerado", "GET", "/notifications", 200, "cliente",
         check=lambda d, h: h["X-Corretoria-Unread-Count"] == "0")
    unauthenticated(g, "GET /notifications", "PATCH /notifications/read", "PATCH " + path)


def proposals_cluster(ctx):
    g, path, status, messages = "PR", "/proposals/{id}", "/proposals/{id}/status", "/proposals/{id}/messages"
    offer = dict(listingId=ctx["match"], amount=480000)
    ids = {"id": case(g, "Cliente propõe sobre anúncio", "POST", "/proposals", 201, "cliente", offer,
                      check=lambda d, h: d["status"] == "PENDING" and d["initiator"] == "CUSTOMER")["id"]}
    case(g, "Efeito: corretor é avisado", "GET", "/notifications", 200, "corretor",
         check=lambda d, h: items(d)[0]["type"] == "NEW_PROPOSAL" and items(d)[0]["proposalId"] == ids["id"])
    from_search = {"id": case(g, "Corretor propõe a partir de busca pública", "POST", "/proposals", 201, "corretor",
                              dict(offer, savedSearchId=ctx["search"]),
                              check=lambda d, h: d["initiator"] == "REALTOR")["id"]}
    case(g, "Campos obrigatórios ausentes", "POST", "/proposals", 400, "cliente", {}, type_="validation-error")
    case(g, "Valor igual ao dobro do preço", "POST", "/proposals", 400, "cliente", dict(offer, amount=1000000),
         type_="invalid-proposal")
    case(g, "Corretor propõe sem busca pública", "POST", "/proposals", 400, "corretor", offer, type_="invalid-proposal")
    case(g, "Corretor usa busca privada", "POST", "/proposals", 400, "corretor",
         dict(offer, savedSearchId=ctx["private_search"]), type_="invalid-proposal")
    case(g, "Anúncio pausado", "POST", "/proposals", 400, "cliente", dict(listingId=ctx["vehicle"], amount=90000),
         type_="invalid-proposal")
    case(g, "Corretor propõe em anúncio de outro", "POST", "/proposals", 403, "corretor2", offer,
         type_="forbidden-operation")
    case(g, "Anúncio inexistente", "POST", "/proposals", 404, "cliente", dict(offer, listingId=999999))
    case(g, "Lista só as próprias", "GET", "/proposals", 200, "cliente", check=lambda d, h: total(d) == 2)
    case(g, "Terceiro não vê nenhuma", "GET", "/proposals", 200, "cliente2", check=lambda d, h: total(d) == 0)
    case(g, "Participante abre", "GET", path, 200, "corretor", ids=ids)
    case(g, "Terceiro", "GET", path, 403, "cliente2", ids=ids)
    case(g, "Administrador não tem acesso", "GET", path, 403, "admin", ids=ids)
    case(g, "Id inexistente, recusado como alheio", "GET", path, 403, "cliente", ids={"id": 999999})
    case(g, "Participante escreve no thread", "POST", messages, 201, "corretor",
         {"content": "Aceita 490 mil?"}, ids, check=lambda d, h: d["id"])
    case(g, "Mensagem vazia", "POST", messages, 400, "corretor", {"content": ""}, ids, type_="validation-error")
    case(g, "Terceiro", "POST", messages, 403, "cliente2", {"content": "Oi"}, ids)
    case(g, "Id inexistente, recusado como alheio", "POST", messages, 403, "cliente", {"content": "Oi"}, {"id": 999999})
    case(g, "Quem propôs tenta aceitar", "PATCH", status, 403, "cliente", {"status": "ACCEPTED"}, ids,
         type_="forbidden-operation")
    case(g, "Terceiro", "PATCH", status, 403, "cliente2", {"status": "ACCEPTED"}, ids)
    case(g, "Contraparte aceita", "PATCH", status, 200, "corretor", {"status": "ACCEPTED"}, ids,
         check=lambda d, h: d["status"] == "ACCEPTED")
    case(g, "Segunda decisão", "PATCH", status, 400, "corretor", {"status": "REJECTED"}, ids, type_="invalid-proposal")
    case(g, "Quem propôs retira", "PATCH", status, 200, "corretor", {"status": "WITHDRAWN"}, from_search,
         check=lambda d, h: d["status"] == "WITHDRAWN")
    case(g, "Id inexistente, recusado como alheio", "PATCH", status, 403, "cliente", {"status": "ACCEPTED"}, {"id": 999999})
    unauthenticated(g, "GET /proposals", "POST /proposals", "GET " + path, "PATCH " + status, "POST " + messages)


def social_cluster(ctx):
    g, realtor = "SO", ctx["realtor"]
    who = {"id": realtor}
    case(g, "Perfil público, sem dado de contato", "GET", "/realtors/{id}", 200, ids=who,
         check=lambda d, h: not {"email", "login"} & d.keys())
    case(g, "Cliente não tem perfil de corretor", "GET", "/realtors/{id}", 404, ids={"id": ctx["customer"]})

    path, ids = "/realtors/{realtorId}/reviews", {"realtorId": realtor}
    case(g, "Cliente que negociou avalia", "PUT", path, 200, "cliente", {"score": 5, "comment": "Ótimo"}, ids)
    case(g, "Avaliar de novo substitui a nota", "PUT", path, 200, "cliente", {"score": 3}, ids,
         check=lambda d, h: d["score"] == 3)
    case(g, "Efeito: uma avaliação, média 3", "GET", path, 200, ids=ids,
         check=lambda d, h: total(d) == 1 and float(h["X-Corretoria-Average-Score"]) == 3)
    case(g, "Nota fora de 1 a 5", "PUT", path, 400, "cliente", {"score": 6}, ids, type_="validation-error")
    case(g, "Cliente que nunca negociou", "PUT", path, 403, "cliente2", {"score": 1}, ids, type_="review-not-allowed")
    case(g, "Corretor não avalia", "PUT", path, 403, "corretor2", {"score": 1}, ids)
    case(g, "Corretor inexistente", "PUT", path, 404, "cliente", {"score": 5}, {"realtorId": 999999})
    case(g, "Consulta a própria avaliação", "GET", path + "/mine", 200, "cliente", ids=ids)
    case(g, "Corretor inexistente", "GET", path + "/mine", 404, "cliente", ids={"realtorId": 999999})

    path, ids = "/listings/{id}/favorite", {"id": ctx["match"]}
    case(g, "Cliente favorita", "PUT", path, 200, "cliente", ids=ids)
    case(g, "Favoritar de novo é idempotente", "PUT", path, 200, "cliente", ids=ids)
    case(g, "Efeito: um favorito", "GET", "/favorites", 200, "cliente", check=lambda d, h: total(d) == 1)
    case(g, "Corretor não favorita", "PUT", path, 403, "corretor", ids=ids)
    case(g, "Anúncio inexistente", "PUT", path, 404, "cliente", ids={"id": 999999})
    case(g, "Corretor não tem favoritos", "GET", "/favorites", 403, "corretor")
    case(g, "Corretor não desfavorita", "DELETE", path, 403, "corretor", ids=ids)
    case(g, "Cliente desfavorita", "DELETE", path, 204, "cliente", ids=ids)
    case(g, "Efeito: lista vazia", "GET", "/favorites", 200, "cliente", check=lambda d, h: total(d) == 0)

    path = "/realtors/{id}/follow"
    case(g, "Cliente acompanha corretor", "PUT", path, 200, "cliente", ids=who)
    case(g, "Efeito: um corretor acompanhado", "GET", "/follows", 200, "cliente", check=lambda d, h: total(d) == 1)
    case(g, "Corretor não acompanha", "PUT", path, 403, "corretor2", ids=who)
    case(g, "Corretor inexistente", "PUT", path, 404, "cliente", ids={"id": 999999})
    case(g, "Corretor não tem lista", "GET", "/follows", 403, "corretor")
    case(g, "Corretor não desfaz", "DELETE", path, 403, "corretor2", ids=who)
    case(g, "Cliente deixa de acompanhar", "DELETE", path, 204, "cliente", ids=who)

    wall, ids = "/realtors/{realtorId}/posts", {"realtorId": realtor}
    post = {"postId": case(g, "Corretor publica no mural", "POST", wall, 201, "corretor",
                           {"content": "Novos imóveis na Aldeota"}, ids)["id"]}
    case(g, "Publicação vazia", "POST", wall, 400, "corretor", {"content": ""}, ids, type_="validation-error")
    case(g, "Mural de outro corretor", "POST", wall, 403, "corretor2", {"content": "Oi"}, ids)
    case(g, "Visitante lê o mural", "GET", wall, 200, ids=ids, check=lambda d, h: total(d) == 1)
    path = "/posts/{postId}"
    case(g, "Dono edita", "PUT", path, 200, "corretor", {"content": "Editado"}, post,
         check=lambda d, h: d["content"] == "Editado")
    case(g, "Edição vazia", "PUT", path, 400, "corretor", {"content": ""}, post, type_="validation-error")
    case(g, "Administrador não edita", "PUT", path, 403, "admin", {"content": "Oi"}, post)
    like = path + "/like"
    case(g, "Curte", "PUT", like, 200, "cliente", ids=post)
    case(g, "Curtir de novo não soma", "PUT", like, 200, "cliente", ids=post, check=lambda d, h: d["likeCount"] == 1)
    case(g, "Publicação inexistente", "PUT", like, 404, "cliente", ids={"postId": 999999})
    case(g, "Descurte", "DELETE", like, 200, "cliente", ids=post, check=lambda d, h: d["likeCount"] == 0)
    case(g, "Publicação inexistente", "DELETE", like, 404, "cliente", ids={"postId": 999999})
    comments = path + "/comments"
    comment = dict(post, commentId=case(g, "Cliente comenta", "POST", comments, 201, "cliente",
                                        {"content": "Obrigado"}, post)["id"])
    case(g, "Comentário vazio", "POST", comments, 400, "cliente", {"content": ""}, post, type_="validation-error")
    case(g, "Publicação inexistente", "POST", comments, 404, "cliente", {"content": "Oi"}, {"postId": 999999})
    one = comments + "/{commentId}"
    case(g, "Comentário de outra pessoa", "DELETE", one, 403, "cliente2", ids=comment)
    case(g, "Dono do mural exclui", "DELETE", one, 204, "corretor", ids=comment)
    case(g, "Comentário inexistente", "DELETE", one, 404, "admin", ids=comment)
    case(g, "Publicação de outro corretor", "DELETE", path, 403, "corretor2", ids=post)
    case(g, "Administrador exclui publicação", "DELETE", path, 204, "admin", ids=post)
    case(g, "Publicação inexistente", "DELETE", path, 404, "admin", ids=post)
    unauthenticated(g, "PUT /realtors/{realtorId}/reviews", "GET /realtors/{realtorId}/reviews/mine",
                    "PUT /listings/{id}/favorite", "DELETE /listings/{id}/favorite", "GET /favorites",
                    "PUT /realtors/{id}/follow", "DELETE /realtors/{id}/follow", "GET /follows",
                    "POST " + wall, "PUT " + path, "DELETE " + path, "PUT " + like, "DELETE " + like,
                    "POST " + comments, "DELETE " + one)


def moderation_cluster(ctx):
    g, path, ids = "MO", "/listings/{id}/reports", {"id": ctx["match"]}
    body = {"reason": "MISLEADING_INFO", "detail": "As fotos não correspondem ao imóvel."}
    report = {"id": case(g, "Cliente denuncia", "POST", path, 201, "cliente", body, ids)["id"]}
    case(g, "Efeito: administrador é avisado", "GET", "/notifications", 200, "admin",
         check=lambda d, h: items(d)[0]["type"] == "LISTING_REPORTED")
    case(g, "Efeito: corretor denunciado não é avisado", "GET", "/notifications", 200, "corretor",
         query="?size=100", check=lambda d, h: all(n["type"] != "LISTING_REPORTED" for n in items(d)))
    case(g, "Motivo ausente", "POST", path, 400, "cliente", {}, ids, type_="validation-error")
    case(g, "Denúncia do próprio anúncio", "POST", path, 403, "corretor", body, ids, type_="forbidden-operation")
    case(g, "Anúncio inexistente", "POST", path, 404, "cliente", body, {"id": 999999})
    case(g, "Segunda denúncia em aberto", "POST", path, 409, "cliente", body, ids)
    case(g, "Administrador vê a fila", "GET", "/reports", 200, "admin", check=lambda d, h: total(d) == 1)
    case(g, "Cliente não vê a fila", "GET", "/reports", 403, "cliente")
    status = "/reports/{id}/status"
    case(g, "Situação ausente", "PATCH", status, 400, "admin", {}, report, type_="validation-error")
    case(g, "Cliente não decide", "PATCH", status, 403, "cliente", {"status": "DISMISSED"}, report)
    case(g, "Devolver para OPEN", "PATCH", status, 403, "admin", {"status": "OPEN"}, report, type_="forbidden-operation")
    case(g, "Administrador acolhe", "PATCH", status, 200, "admin", {"status": "REVIEWED"}, report,
         check=lambda d, h: d["status"] == "REVIEWED")
    case(g, "Efeito: o anúncio continua no ar", "GET", "/listings/{id}", 200, ids=ids,
         check=lambda d, h: d["status"] == "ACTIVE")
    case(g, "Segunda decisão", "PATCH", status, 403, "admin", {"status": "DISMISSED"}, report, type_="forbidden-operation")
    case(g, "Denúncia inexistente", "PATCH", status, 404, "admin", {"status": "REVIEWED"}, {"id": 999999})
    case(g, "Denunciante acompanha, sem saber quem decidiu", "GET", "/reports/mine", 200, "cliente",
         check=lambda d, h: items(d)[0]["status"] == "REVIEWED" and not items(d)[0].get("decidedBy"))
    unauthenticated(g, "POST " + path, "GET /reports", "GET /reports/mine", "PATCH " + status)


def support_cluster(ctx):
    g, status = "AP", "/donations/{id}/status"
    donation = {"id": case(g, "Cliente doa e quer aparecer", "POST", "/donations", 201, "cliente",
                           {"amount": 25, "publiclyVisible": True}, check=lambda d, h: d["status"] == "PENDING")["id"]}
    hidden = {"id": case(g, "Doação sem aparecer no ranking", "POST", "/donations", 201, "cliente2",
                         {"amount": 40, "publiclyVisible": False})["id"]}
    canceled = {"id": case(g, "Doação a ser cancelada", "POST", "/donations", 201, "cliente", {"amount": 10})["id"]}
    case(g, "Valor abaixo do mínimo", "POST", "/donations", 400, "cliente", {"amount": 0.5}, type_="validation-error")
    case(g, "Efeito: pendente não entra no ranking", "GET", "/supporters", 200, check=lambda d, h: total(d) == 0)
    case(g, "Lista as próprias", "GET", "/donations/mine", 200, "cliente", check=lambda d, h: total(d) == 2)
    case(g, "Administrador vê a fila", "GET", "/donations", 200, "admin", check=lambda d, h: total(d) == 3)
    case(g, "Cliente não vê a fila", "GET", "/donations", 403, "cliente")
    case(g, "Doador tenta confirmar", "PATCH", status, 403, "cliente", {"status": "CONFIRMED"}, donation,
         type_="forbidden-operation")
    case(g, "Doação de outra pessoa", "PATCH", status, 403, "cliente2", {"status": "CANCELED"}, donation)
    case(g, "Doador cancela a pendente", "PATCH", status, 200, "cliente", {"status": "CANCELED"}, canceled)
    case(g, "Administrador confirma", "PATCH", status, 200, "admin", {"status": "CONFIRMED"}, donation)
    case(g, "Administrador confirma a doação oculta", "PATCH", status, 200, "admin", {"status": "CONFIRMED"}, hidden)
    case(g, "Doação já concluída", "PATCH", status, 403, "admin", {"status": "CANCELED"}, donation,
         type_="forbidden-operation")
    case(g, "Id inexistente", "PATCH", status, 404, "admin", {"status": "CONFIRMED"}, {"id": 999999})
    case(g, "Efeito: ranking só com quem aceitou aparecer", "GET", "/supporters", 200, query="?period=MONTH",
         check=lambda d, h: total(d) == 1)
    case(g, "Efeito: o total soma também a doação oculta", "GET", "/supporters/summary", 200, query="?period=ALL",
         check=lambda d, h: 65 in [v for v in d.values() if isinstance(v, (int, float))])
    unauthenticated(g, "POST /donations", "GET /donations", "GET /donations/mine", "PATCH " + status)


def subscriptions_cluster(ctx):
    g, status = "AS", "/subscriptions/{id}/status"
    case(g, "Plano público", "GET", "/subscriptions/plan", 200)
    ids = {"id": case(g, "Corretor pede destaque", "POST", "/subscriptions", 201, "corretor",
                      check=lambda d, h: d["status"] == "PENDING")["id"]}
    case(g, "Cliente não assina", "POST", "/subscriptions", 403, "cliente")
    case(g, "Segundo pedido pendente", "POST", "/subscriptions", 409, "corretor")
    case(g, "Lista as próprias", "GET", "/subscriptions/mine", 200, "corretor", check=lambda d, h: total(d) == 1)
    case(g, "Cliente não tem assinaturas", "GET", "/subscriptions/mine", 403, "cliente")
    case(g, "Administrador vê a fila", "GET", "/subscriptions", 200, "admin", check=lambda d, h: total(d) == 1)
    case(g, "Corretor não vê a fila", "GET", "/subscriptions", 403, "corretor")
    case(g, "Corretor tenta ativar o próprio destaque", "PATCH", status, 403, "corretor", {"status": "ACTIVE"}, ids,
         type_="forbidden-operation")
    case(g, "Assinatura de outro corretor", "PATCH", status, 403, "corretor2", {"status": "CANCELED"}, ids)
    case(g, "Efeito: sem pagamento não há destaque", "GET", "/listings", 200, query="?highlighted=true",
         check=lambda d, h: total(d) == 0)
    case(g, "Administrador ativa", "PATCH", status, 200, "admin", {"status": "ACTIVE"}, ids,
         check=lambda d, h: d["status"] == "ACTIVE" and d["endsAt"])
    case(g, "Efeito: anúncios do corretor em destaque", "GET", "/listings", 200, query="?highlighted=true",
         check=lambda d, h: total(d) == 2)
    case(g, "Id inexistente", "PATCH", status, 404, "admin", {"status": "ACTIVE"}, {"id": 999999})
    unauthenticated(g, "POST /subscriptions", "GET /subscriptions", "GET /subscriptions/mine", "PATCH " + status)


def password_cluster(ctx):
    g, recovery, reset = "SE", "/auth/password-recovery", "/auth/password-reset"
    case(g, "Usuário atual", "GET", "/users/me", 200, "cliente2", check=lambda d, h: d["login"] == "cliente.evidencia")
    unauthenticated(g, "GET /users/me")
    mail = "cliente.evidencia@corretoria.app"
    subject = lambda: [m for m in mails(mail) if "senha" in m["Subject"].lower()]
    case(g, "E-mail inválido", "POST", recovery, 400, body={"email": "nao-e-email"}, type_="validation-error")
    case(g, "Conta inexistente: mesma resposta", "POST", recovery, 202, body={"email": "ninguem@corretoria.app"})
    case(g, "Conta existente", "POST", recovery, 202, body={"email": mail})
    sent = wait_until(subject)
    transcripts[g].append(f"VERIFICAÇÃO DE EFEITO\n  Link recebido no Mailpit: {bool(sent)}\n")
    if not sent:
        results[-1]["problems"].append("e-mail não recebido")
        return
    _, _, raw = http("GET", f"{MAILPIT}/api/v1/message/{sent[0]['ID']}")
    token = re.search(r"token=([\w\-]+)", json.loads(raw)["Text"]).group(1)
    new = dict(token=token, newPassword="evidencia67890", confirmPassword="evidencia67890")
    case(g, "Campos ausentes", "POST", reset, 400, body={}, type_="validation-error")
    case(g, "Link desconhecido", "POST", reset, 400, body=dict(new, token="nao-existe"),
         type_="invalid-password-reset-token")
    case(g, "Confirmação divergente", "POST", reset, 400, body=dict(new, confirmPassword="outra12345"),
         type_="invalid-password")
    case(g, "Redefine a senha", "POST", reset, 204, body=new)
    case(g, "Efeito: o link só funciona uma vez", "POST", reset, 400, body=new, type_="invalid-password-reset-token")
    case(g, "Efeito: o token de acesso anterior foi derrubado", "GET", "/users/me", 401, "cliente2")
    case(g, "Efeito: login com a senha nova", "POST", "/auth/login", 200,
         body={"login": "cliente.evidencia", "password": "evidencia67890"})
    case(g, "Efeito: a senha antiga não entra", "POST", "/auth/login", 401,
         body={"login": "cliente.evidencia", "password": "evidencia12345"}, type_="authentication-failed")
    for _ in range(4):
        case(g, "Pedido repetido: 202 mesmo acima do limite", "POST", recovery, 202, body={"email": mail})
        time.sleep(1)
    time.sleep(3)
    count = len(subject())
    transcripts[g].append(f"VERIFICAÇÃO DE EFEITO\n  5 pedidos na hora, {count} e-mails enviados (limite: 3)\n")
    if count != 3:
        results[-1]["problems"].append(f"{count} e-mails, esperado 3")


def declared_pairs():
    _, _, raw = http("GET", API + "/v3/api-docs")
    return {(f"{method.upper()} {path.replace('/api/v1', '', 1)}", int(status))
            for path, operations in json.loads(raw)["paths"].items()
            for method, operation in operations.items() for status in operation["responses"]}


def write_report(missing, undeclared):
    for group, (slug, title) in GROUPS.items():
        header = f"{title}\nColetado em {datetime.now():%d/%m/%Y %H:%M} contra {API}\n\n"
        (OUT / f"{group}-{slug}.txt").write_text(
            header + "\n".join(transcripts[group]), encoding="utf-8", newline="\n")
    failed = [r for r in results if r["problems"]]
    pairs = {(r["endpoint"], r["status"]) for r in results}
    lines = ["# Evidências da Fase 2", "",
             f"Coletadas em {datetime.now():%d/%m/%Y %H:%M} por [`coletar.py`](coletar.py), contra a pilha do",
             "Docker Compose com banco recém-criado: PostgreSQL, MinIO e Mailpit reais.", "",
             "Cada grupo tem um arquivo com a transcrição completa das requisições e respostas. Tokens e",
             "senhas foram omitidos.", "",
             f"**Resultado:** {len(results) - len(failed)} de {len(results)} cenários conformes, cobrindo "
             f"{len(pairs)} pares (endpoint, retorno).",
             f"**Pares do OpenAPI sem cenário:** {len(missing)}.", ""]
    lines += [f"- `{e}` → {s}" for e, s in sorted(missing)]
    if undeclared:
        lines += ["**Retornos observados que o OpenAPI não declara:**", ""]
        lines += [f"- `{e}` → {s}" for e, s in sorted(undeclared)] + [""]
    lines += ["Em cada linha, o `type` é o do ProblemDetail. ✔ indica que o efeito ou o conteúdo da resposta",
              "também foi conferido, além do status.", ""]
    for group, (slug, title) in GROUPS.items():
        lines += [f"## {title}", "", f"Transcrição: [`{group}-{slug}.txt`]({group}-{slug}.txt)", "",
                  "| # | Endpoint | Cenário | Status | `type` | Resultado |", "|---|---|---|---:|---|---|"]
        for r in (r for r in results if r["group"] == group):
            outcome = "❌ " + "; ".join(r["problems"]) if r["problems"] else "✅" + (" ✔" if r["checked"] else "")
            kind = f"`{r['type']}`" if r["type"] else "—"
            lines.append(f"| {r['code']} | `{r['endpoint']}` | {r['title']} | {r['status']} | {kind} | {outcome} |")
        lines.append("")
    (OUT / "000-resumo.md").write_text("\n".join(lines), encoding="utf-8", newline="\n")
    return failed


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    register("corretor.evidencia", "ROLE_REALTOR")
    register("cliente.evidencia", "ROLE_CUSTOMER")
    login("corretor", "corretor.demo", "corretor12345")
    login("cliente", "cliente.demo", "cliente12345")
    login("admin", "admin.demo", "admin12345")
    login("corretor2", "corretor.evidencia", "evidencia12345")
    login("cliente2", "cliente.evidencia", "evidencia12345")
    _, _, raw = http("GET", V1 + "/users/me", headers={"Authorization": "Bearer " + tokens["cliente"]})
    ctx = {"realtor": me("corretor"), "customer": me("cliente"), "customer_mail": json.loads(raw)["email"]}
    for cluster in (listings_cluster, saved_searches_cluster, notifications_cluster, proposals_cluster,
                    social_cluster, moderation_cluster, support_cluster, subscriptions_cluster, password_cluster):
        cluster(ctx)
    declared = declared_pairs()
    observed = {(r["endpoint"], r["status"]) for r in results}
    missing = {p for p in declared - observed if p[0] not in PHASE_1}
    undeclared = observed - declared
    failed = write_report(missing, undeclared)
    print(f"\n{len(results)} cenários, {len(failed)} divergentes; sem cenário: {sorted(missing)}; "
          f"não declarados: {sorted(undeclared)}")
    sys.exit(1 if failed or missing else 0)


if __name__ == "__main__":
    main()
