import { abrirInventarioPelaFazenda } from "./percurso";
import { test, expect, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { selecionarGrupoAmbiental, selecionarParametroAmbiental } from "./percurso";
const backend="http://127.0.0.1:18081";
test.use({hasTouch:true});
async function preparar(request:APIRequestContext){
 async function post(path:string,data:unknown,token?:string){const r=await request.post(`${backend}${path}`,{data,headers:token?{Authorization:`Bearer ${token}`}:{}});expect(r.ok(),await r.text()).toBeTruthy();return r.json();}
 const email=`solo55-${randomUUID()}@agricycle.local`, senha="SenhaFinalP03!";
 const admin=await post("/api/autenticacao/entrar",{email:"admin@agricycle.local",senha:"AdminP03!"});
 await post("/api/admin/usuarios",{nome:"Solo55",email,senhaTemporaria:"TempP03!!",papel:"USUARIO"},admin.token);
 const temp=await post("/api/autenticacao/entrar",{email,senha:"TempP03!!"});await post("/api/autenticacao/trocar-senha-temporaria",{senhaAtual:"TempP03!!",novaSenha:senha},temp.token);
 const {token}=await post("/api/autenticacao/entrar",{email,senha});const cmd=(versaoEsperada:number)=>({versaoEsperada,chaveIdempotente:randomUUID()});
 const projeto=await post("/api/trabalho/projetos",{nome:"Solo e nitrogênio",...cmd(0)},token);
 const fazenda=await post(`/api/trabalho/projetos/${projeto.id}/fazendas`,{nome:"Fazenda Solo55",areaTotal:"10",areaProdutiva:"10",regiaoId:"UNIDADE_FEDERATIVA:Mato Grosso",talhoes:[{nome:"Norte",area:"10"}],...cmd(1)},token);
 const inv=await post(`/api/trabalho/fazendas/${fazenda.id}/inventarios`,{nome:"Safra Solo55",dataInicial:"2026-01-01",dataFinal:"2026-12-31",modoTerritorial:"COM_TALHOES",talhaoIds:fazenda.talhoes.map((t:{id:string})=>t.id),condicaoClimatica:"WARM",...cmd(1)},token);
 const ciclo=await post(`/api/trabalho/revisoes/${inv.revisao.id}/ciclos`,cmd(1),token);
 const medida=(valor:string,unidade:string)=>({valor,unidade,escala:6});
 const documento={...ciclo.documento,schemaVersao:11,nome:"Milho55",culturaCodigo:"maize",dataInicial:"2026-01-01",dataFinal:"2026-12-31",area:medida("2","ha"),producao:medida("6","t"),
  contextoAmbiental:{baseProducao:"MASSA_FRESCA",personalizacaoProducao:{ativo:false,campos:[],camposConvertidos:["fracaoMateriaSecaManual","fracaoCarbonoMateriaSeca"]},personalizacaoNitrogenio:{ativo:false,campos:["fracaoAreaRenovadaAnualmente"],camposConvertidos:["fracaoAreaRenovadaAnualmente"]},fracaoAreaRenovadaAnualmente:medida("","fracao"),irrigacaoMmAno:medida("0","mm/ano"),profundidadeRaizM:medida("1","m"),nitrogenioAbsorvidoCulturaKgNHa:medida("60","kg N/ha"),nitrogenioPastejoCppKgN:medida("0","kg N"),nitrogenioPastejoSoKgN:medida("0","kg N"),fracaoResiduosRemovida:medida("0","fracao"),perdaCarbonoSoloTC:medida("0","t C"),areaSoloOrganicoHa:medida("0","ha")},
  etapas:[{id:randomUUID(),tipo:"FERTILIZACAO_BASE",nome:"Adubação",declaracao:"INFORMADO",fonte:{modo:"CONSOLIDADA",talhaoIds:[]},entradas:[{id:randomUUID(),produto:"Urea",tipo:"FERTILIZANTE_MINERAL",declaracao:"INFORMADO",quantidade:medida("100","kg/ha"),mineral:{grupo:"UREA"}}]}]};
 const r=await request.put(`${backend}/api/trabalho/ciclos/${ciclo.id}/documento`,{data:{documento,sessaoEdicao:randomUUID(),...cmd(1)},headers:{Authorization:`Bearer ${token}`}});expect(r.ok(),await r.text()).toBeTruthy();
 return {email,senha,token,inv,ciclo,headers:{Authorization:`Bearer ${token}`}};
}
async function entrar(page:Page,f:{email:string;senha:string}){await page.goto("/");await page.getByLabel("E-mail",{exact:true}).fill(f.email);await page.getByLabel("Senha",{exact:true}).fill(f.senha);await page.getByRole("button",{name:"Entrar",exact:true}).click();}
async function contexto(page:Page){await abrirInventarioPelaFazenda(page, "Safra Solo55");await page.getByRole("button",{name:"Escopo e contexto",exact:true}).click();}
async function salvar(page:Page){await page.getByRole("button",{name:"Salvar fatores personalizados",exact:true}).click();await expect(page.getByText("Fatores personalizados salvos",{exact:true})).toBeVisible();}

test("um único botão revela os valores e preserva os ajustes ao criar o Inventário", async ({ page, request }, info) => {
  const f = await preparar(request); await entrar(page, f);
  await page.getByRole("button", { name: "Abrir projeto Solo e nitrogênio", exact: true }).click();
  await page.getByRole("button", { name: "Abrir Fazenda Fazenda Solo55", exact: true }).click();
  await page.getByRole("button", { name: "Novo inventário", exact: true }).click();
  await page.getByLabel("Nome do inventário", { exact: true }).fill("Contexto personalizado");
  await page.getByLabel("Data inicial", { exact: true }).fill("2026-01-01");
  await page.getByLabel("Data final", { exact: true }).fill("2026-12-31");
  const painel = page.getByRole("group", { name: "Contexto ambiental", exact: true });
  await expect(painel.getByRole("combobox", { name: "Condição climática", exact: true })).toHaveCount(0);
  const abrir = painel.getByRole("button", { name: "Usar fatores personalizados", exact: true });
  await expect(abrir).toHaveCount(1); await expect(abrir).toHaveAttribute("aria-expanded", "false");
  await expect(painel.getByRole("checkbox")).toHaveCount(0);
  await painel.screenshot({ path: info.outputPath("contexto-recolhido.png") });
  await abrir.focus(); await abrir.press("Enter");
  await expect(abrir).toHaveAttribute("aria-expanded", "true");
  await expect(painel.getByRole("checkbox")).toHaveCount(4);
  await expect(painel.getByRole("checkbox", { checked: true })).toHaveCount(0);
  await expect(painel.getByRole("textbox")).toHaveCount(0);
  await painel.screenshot({ path: info.outputPath("contexto-opcoes.png") });
  await painel.getByRole("checkbox", { name: "Personalizar pH", exact: true }).check();
  await painel.getByLabel("pH do solo", { exact: true }).fill("6,2");
  await painel.getByRole("checkbox", { name: "Personalizar precipitação", exact: true }).check();
  await painel.getByLabel("Precipitação anual", { exact: true }).fill("1000");
  await painel.getByRole("checkbox", { name: "Personalizar teor de argila", exact: true }).check();
  await painel.getByLabel("Teor de argila", { exact: true }).fill("0");
  await abrir.click(); await expect(painel.getByRole("textbox")).toHaveCount(0);
  await expect(painel.getByText("3 valores personalizados em uso.", { exact: true })).toBeVisible();
  await abrir.click();
  await expect(painel.getByLabel("pH do solo", { exact: true })).toHaveValue("6,20");
  await expect(painel.getByLabel("Precipitação anual", { exact: true })).toHaveValue("1000,00");
  await expect(painel.getByLabel("Teor de argila", { exact: true })).toHaveValue("0,00");
  await painel.getByRole("checkbox", { name: "Personalizar teor de argila", exact: true }).uncheck();
  await expect(painel.getByLabel("Teor de argila", { exact: true })).toHaveCount(0);
  await painel.getByRole("checkbox", { name: "Personalizar teor de argila", exact: true }).check();
  await expect(painel.getByLabel("Teor de argila", { exact: true })).toHaveValue("0,00");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
  const resposta = page.waitForResponse(response => response.url().endsWith("/inventarios") && response.request().method() === "POST");
  await page.getByRole("button", { name: "Criar inventário", exact: true }).click();
  const criado = await resposta; expect(criado.ok(), await criado.text()).toBeTruthy();
  const { revisao } = await criado.json();
  expect(revisao.contexto.solo).toMatchObject({ ph: "6.2", personalizacao: { ativo: true, campos: ["ph"] }, teorArgilaPercentual: { valor: "0", unidade: "%" }, personalizacaoNitrogenio: { ativo: true, campos: ["teorArgilaPercentual"] } });
  expect(revisao.contexto.precipitacao).toMatchObject({ valor: "1000", unidade: "mm/ano" });
  expect(revisao.contexto.personalizacaoPrecipitacao).toMatchObject({ ativo: true, campos: ["precipitacao"] });
  expect(revisao.contexto.solo.carbonoOrganicoSolo).toBeUndefined();
});

test("solo e chuva mantêm seleção, herança e ajuda por teclado e toque após recarga",async({page,request},info)=>{
 const f=await preparar(request);await entrar(page,f);await contexto(page);
 const geral=page.getByRole("region",{name:"Teor de argila da Revisão",exact:true});
 const talhao=page.getByRole("region",{name:"Teor de argila do Talhão Norte",exact:true});
 const abrir=page.getByRole("button",{name:"Usar fatores personalizados",exact:true});await expect(abrir).toHaveAttribute("aria-expanded","false");await abrir.click();
 await geral.getByRole("checkbox",{name:"Personalizar teor de argila",exact:true}).check();await geral.getByLabel("Teor de argila",{exact:true}).fill("27");
 await talhao.getByRole("checkbox",{name:"Personalizar teor de argila",exact:true}).check();await talhao.getByLabel("Teor de argila",{exact:true}).fill("0");
 const chuva=page.getByRole("region",{name:"Precipitação da Revisão",exact:true});await chuva.getByRole("checkbox",{name:"Personalizar precipitação",exact:true}).check();await chuva.getByLabel("Precipitação anual",{exact:true}).fill("1000");await salvar(page);
 await abrir.click();await expect(abrir).toHaveAttribute("aria-expanded","false");await expect(page.getByText("3 valores personalizados em uso.",{exact:true})).toBeVisible();await salvar(page);await abrir.click();
 await talhao.getByRole("checkbox",{name:"Personalizar teor de argila",exact:true}).uncheck();await expect(talhao.getByText(/Teor de argila: 27 % · Ajuste da Revisão/)).toHaveCount(0);await salvar(page);
 await page.reload();await contexto(page);await expect(talhao.getByRole("checkbox",{name:"Personalizar teor de argila",exact:true})).not.toBeChecked();await expect(talhao.getByText(/Teor de argila: 27 % · Ajuste da Revisão/)).toHaveCount(0);
 await talhao.getByRole("checkbox",{name:"Personalizar teor de argila",exact:true}).check();await expect(talhao.getByLabel("Teor de argila",{exact:true})).toHaveValue("0,00");
 await geral.getByLabel("Teor de argila",{exact:true}).fill("");await expect(geral.getByLabel("Teor de argila",{exact:true})).toHaveAttribute("aria-invalid","true");await salvar(page);
 await geral.getByRole("button",{name:"Voltar ao valor default",exact:true}).click();await expect(geral.getByLabel("Teor de argila",{exact:true})).toHaveCount(0);await salvar(page);
 const ajuda=geral.getByRole("button",{name:"Ajuda sobre Teor de argila da Revisão",exact:true});await ajuda.tap();await expect(geral.getByRole("region",{name:"Ajuda: Teor de argila da Revisão",exact:true})).toBeVisible();await ajuda.press("Escape");await expect(ajuda).toBeFocused();await ajuda.press("Enter");await page.screenshot({path:info.outputPath("solo-ajuda.png"),fullPage:true});await ajuda.press("Escape");
 await expect(page.getByLabel(/Fonte de (teor|carbono|precipitação)/i)).toHaveCount(0);expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();
 const hist=await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`,{headers:f.headers});expect(await hist.json()).toHaveLength(0);
});
test("manejo necessário e renovação automática salvam sem citação e sem executar cálculo",async({page,request},info)=>{
 const f=await preparar(request);await entrar(page,f);
 async function abrir(){await abrirInventarioPelaFazenda(page, "Safra Solo55");await page.getByRole("button",{name:"Retomar preenchimento do Ciclo 1",exact:true}).click();await page.getByRole("button",{name:"Parâmetros ambientais",exact:true}).click();}
 await abrir();await selecionarGrupoAmbiental(page,"Água, raízes e nitrogênio");const editor=page.locator(".mt-parameter-editor");await expect(editor.getByLabel("Irrigação anual (mm/ano)",{exact:true})).toHaveValue("0,00");await expect(editor.getByLabel(/Fonte/)).toHaveCount(0);await editor.getByLabel("Irrigação anual (mm/ano)",{exact:true}).fill("");await expect(page.getByText("Salvo no servidor",{exact:true})).toBeVisible();
 await selecionarGrupoAmbiental(page,"Resíduos e solo");await selecionarParametroAmbiental(page,"fracaoAreaRenovadaAnualmente");const renovacao=page.getByRole("region",{name:"Renovação anual",exact:true});await expect(renovacao.getByText(/Renovação efetiva: 1,00 fração · Padrão do método/)).toBeVisible();await renovacao.getByRole("checkbox",{name:"Usar fatores personalizados",exact:true}).check();await expect(renovacao.getByLabel("Fração da área renovada por ano",{exact:true})).toHaveAttribute("aria-invalid","true");await renovacao.getByLabel("Fração da área renovada por ano",{exact:true}).fill("0");await expect(page.getByText("Salvo no servidor",{exact:true})).toBeVisible();await renovacao.getByRole("checkbox",{name:"Usar fatores personalizados",exact:true}).uncheck();await expect(page.getByText("Salvo no servidor",{exact:true})).toBeVisible();
 await page.reload();await abrir();await selecionarGrupoAmbiental(page,"Resíduos e solo");await selecionarParametroAmbiental(page,"fracaoAreaRenovadaAnualmente");await expect(renovacao.getByRole("checkbox",{name:"Usar fatores personalizados",exact:true})).not.toBeChecked();await renovacao.getByRole("checkbox",{name:"Usar fatores personalizados",exact:true}).check();await expect(renovacao.getByLabel("Fração da área renovada por ano",{exact:true})).toHaveValue("0,00");await expect(page.getByText("Salvo no servidor",{exact:true})).toBeVisible();await page.screenshot({path:info.outputPath("renovacao.png"),fullPage:true});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();
 const r=await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/requisitos-calculo`,{headers:f.headers});const consulta=await r.json();expect(consulta.calculos.find((c:{motor:string})=>c.motor==="NITRATE_LEACHING").requisitos.some((r:{codigo:string;situacao:string})=>r.codigo==="irrigacaoMmAno"&&r.situacao==="AUSENTE")).toBeTruthy();const hist=await request.get(`${backend}/api/trabalho/ciclos/${f.ciclo.id}/resultados`,{headers:f.headers});expect(await hist.json()).toHaveLength(0);
});

test("referência ausente revela entrada necessária sem ativar o backup desligado",async({page,request},info)=>{
 const f=await preparar(request);
 // Resposta sem referência exercita a borda de apresentação; ausência real é validada no teste HTTP/H2.
 await page.route(`**/api/trabalho/inventarios/${f.inv.id}`,async route=>{const resposta=await route.fetch();const dados=await resposta.json();delete dados.revisao.contexto.fatoresRegionais.clayContent;delete dados.revisao.contexto.fatoresRegionais.precipitationFactor;dados.revisao.contexto.solo={...dados.revisao.contexto.solo,teorArgilaPercentual:{valor:"99",unidade:"%",fonte:"Laudo anterior"},personalizacaoNitrogenio:{ativo:false,campos:["teorArgilaPercentual"],camposConvertidos:["teorArgilaPercentual","carbonoOrganicoSolo"]}};dados.revisao.contexto.precipitacao={valor:"999",unidade:"mm/ano"};dados.revisao.contexto.personalizacaoPrecipitacao={ativo:false,campos:["precipitacao"],camposConvertidos:["precipitacao"]};await route.fulfill({response:resposta,json:dados});});
 await entrar(page,f);await contexto(page);
 const solo=page.getByRole("region",{name:"Teor de argila da Revisão",exact:true}), chuva=page.getByRole("region",{name:"Precipitação da Revisão",exact:true});
 await expect(solo.getByLabel("Teor de argila necessário",{exact:true})).toHaveValue("");await solo.getByLabel("Teor de argila necessário",{exact:true}).fill("30");await chuva.getByLabel("Precipitação anual necessária",{exact:true}).fill("1000");
 await expect(page.getByRole("button",{name:"Usar fatores personalizados",exact:true})).toHaveAttribute("aria-expanded","false");await salvar(page);
 const revisao=await (await request.get(`${backend}/api/trabalho/revisoes/${f.inv.revisao.id}`,{headers:f.headers})).json();expect(revisao.contexto.solo.teorArgilaPercentual.valor).toBe("99");expect(revisao.contexto.solo.dadosNecessarios.teorArgilaPercentual.valor).toBe("30");expect(revisao.contexto.precipitacao.valor).toBe("999");expect(revisao.contexto.precipitacaoNecessaria.valor).toBe("1000");expect(revisao.contexto.solo.personalizacaoNitrogenio.ativo).toBe(false);
 await page.screenshot({path:info.outputPath("solo-dado-necessario.png"),fullPage:true});expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy();
});
