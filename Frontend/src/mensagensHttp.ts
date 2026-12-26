/** Mantém falhas de comunicação distintas de uma rejeição confirmada pelo servidor. */
export async function enviarPedido(url: string, options: RequestInit): Promise<Response> {
  try { return await fetch(url, options); }
  catch {
    if (!options.method || options.method === "GET" || url.endsWith("/autenticacao/entrar")) {
      throw new Error("O serviço não respondeu. Confira sua conexão e tente novamente.");
    }
    throw new Error("Não recebemos a confirmação. Mantenha esta tela aberta. Confira sua conexão e tente novamente sem alterar os dados.");
  }
}

export async function mensagemDaResposta(response: Response): Promise<string> {
  const dados: unknown = await response.json().catch(() => null);
  const texto = dados && typeof dados === "object" && "message" in dados ? dados.message : null;
  if (typeof texto === "string" && texto.trim() && !/^\s*[<{\[]/.test(texto)) return texto;
  if (response.status >= 500) return "O serviço está indisponível no momento. Mantenha esta tela aberta e tente novamente em instantes.";
  if (response.status === 401 && response.url.endsWith("/autenticacao/entrar")) return "Não foi possível entrar. Confira seu e-mail e sua senha e tente novamente.";
  switch (response.status) {
    case 401: return "Sua sessão não está mais ativa. Entre novamente para continuar.";
    case 403: return "Sua conta não tem permissão para esta ação. Confira seu acesso com o administrador.";
    case 404: return "Não encontramos o registro solicitado. Volte à lista e confira se ele ainda está disponível.";
    case 409: return "Os dados informados estão em conflito com o cadastro. Confira a versão salva antes de tentar novamente.";
    case 429: return "Recebemos muitas tentativas em pouco tempo. Aguarde um momento e tente novamente.";
    default: return "Não foi possível concluir esta ação. Confira os dados informados e tente novamente.";
  }
}

export async function lerResposta<T>(response: Response): Promise<T> {
  try { return await response.json() as T; }
  catch {
    throw new Error("A resposta chegou incompleta e não conseguimos confirmar o resultado. Mantenha esta tela aberta e tente novamente sem alterar os dados.");
  }
}
