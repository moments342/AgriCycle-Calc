#!/usr/bin/env python3
"""Cria a conta de teste e verifica os acessos sem imprimir senhas ou tokens."""
import argparse
import json
from pathlib import Path
import urllib.error
import urllib.request


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("credentials", type=Path)
    parser.add_argument("--api", default="http://127.0.0.1:18080")
    args = parser.parse_args()
    credentials = json.loads(args.credentials.read_text(encoding="utf-8"))
    sessions = []

    def request(path, method="GET", body=None, token=None):
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        data = json.dumps(body).encode() if body is not None else None
        req = urllib.request.Request(args.api + path, data=data, headers=headers, method=method)
        with urllib.request.urlopen(req, timeout=30) as response:
            content = response.read()
            return json.loads(content) if content else None

    def login(account, password_field="password"):
        response = request("/api/autenticacao/entrar", "POST", {
            "email": account["email"], "senha": account[password_field],
        })
        sessions.append(response["token"])
        return response

    try:
        admin = login(credentials["admin"])
        assert admin["usuario"]["papel"] == "ADMINISTRADOR", "Perfil administrativo incorreto"
        users = request("/api/admin/usuarios", token=admin["token"])
        test_account = credentials["test"]
        found = next((user for user in users if user["email"] == test_account["email"]), None)
        if found is None:
            found = request("/api/admin/usuarios", "POST", {
                "nome": "Conta de teste AgCalc", "email": test_account["email"],
                "senhaTemporaria": test_account["temporaryPassword"], "papel": "USUARIO",
            }, admin["token"])
        assert found["papel"] == "USUARIO", "A conta de teste deve ter acesso de usuário"
        if found["senhaTemporaria"]:
            temporary = login(test_account, "temporaryPassword")
            request("/api/autenticacao/trocar-senha-temporaria", "POST", {
                "senhaAtual": test_account["temporaryPassword"], "novaSenha": test_account["password"],
            }, temporary["token"])
        test = login(test_account)
        assert not test["exigeTrocaSenha"], "Troca da senha temporária não foi concluída"
        for account in [admin, test]:
            session = request("/api/autenticacao/sessao", token=account["token"])
            assert session["status"] == "ATIVO", "Conta inativa"
            assert request("/api/trabalho/projetos", token=account["token"]) == [], "Há projetos inesperados"
            assert request("/api/trabalho/inventarios", token=account["token"]) == [], "Há inventários inesperados"
            print(f"Acesso validado: {session['email']} / {session['papel']}; trabalho vazio")
        try:
            request("/api/admin/usuarios", token=test["token"])
        except urllib.error.HTTPError as error:
            assert error.code == 403, "Resposta inesperada na proteção administrativa"
        else:
            raise AssertionError("A conta de teste acessou a administração")
        users = request("/api/admin/usuarios", token=admin["token"])
        assert len(users) == 2, "A implantação deve ter exatamente duas contas"
        print("Proteção administrativa validada; exatamente duas contas cadastradas")
    finally:
        for token in sessions:
            request("/api/autenticacao/sair", "POST", token=token)


if __name__ == "__main__":
    main()
