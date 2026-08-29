import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { mkdtemp } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import { after, afterEach, before, beforeEach, test } from "node:test";

const HOST = "127.0.0.1";
const PORT = 4183;
const BASE_URL = `http://${HOST}:${PORT}`;
const CHROME_PATH = process.env.CHROME_PATH ?? "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const delay = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));
const identifiedCyclePath = "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180";
const completedCyclePath = `${identifiedCyclePath}&cycleProduction=612&cycleStep=conclusion&cycleStatus=completed`;
const withoutPlotsCompletedCyclePath = "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=without-plots&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=420&cycleProduction=1428&cycleMoisture=13&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleQuantity_fertilization=82&cycleStep=conclusion&cycleStatus=completed";
const completedSoyCycle = encodeURIComponent(JSON.stringify([{
  number: 1,
  plotCode: "A01",
  crop: "Soja",
  season: "Verão 2026",
  startDate: "2026-01-15",
  endDate: "2026-05-20",
  area: "180",
  production: "612",
  moisture: "13",
  selectedStages: [],
  stageInputs: {},
}]));
const completedPlotCycles = encodeURIComponent(JSON.stringify([
  {
    number: 1,
    plotCode: "A01",
    crop: "Soja",
    season: "Verão 2026",
    startDate: "2026-01-15",
    endDate: "2026-05-20",
    area: "180",
    production: "612",
    moisture: "13",
    selectedStages: [],
    stageInputs: {},
  },
  {
    number: 2,
    plotCode: "B02",
    crop: "Milho",
    season: "Safrinha 2026",
    startDate: "2026-06-01",
    endDate: "2026-09-30",
    area: "164",
    production: "540",
    moisture: "14",
    selectedStages: [],
    stageInputs: {},
  },
]));
const pendingFertilizationCopy = encodeURIComponent(JSON.stringify([{
  stageId: "fertilization",
  destinationType: "plot",
  destinationId: "B02",
  destinationLabel: "Talhão B02 · Várzea",
  inputs: [{ name: "Ureia", quantity: "82" }],
}]));
const partialResultsPath = `/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedSoyCycle}&cycleNumber=2&cyclePlot=A01&cycleCrop=Milho&cycleSeason=Safrinha%202026&cycleStart=2026-06-01&cycleEnd=2026-09-30&cycleArea=180&cycleProduction=540&cycleStep=inputs&inventorySection=results`;
const finalResultsPath = `/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedPlotCycles}&cycleNumber=2&cyclePlot=B02&cycleCrop=Milho&cycleSeason=Safrinha%202026&cycleStart=2026-06-01&cycleEnd=2026-09-30&cycleArea=164&cycleProduction=540&cycleStep=conclusion&cycleStatus=completed&cycleOutcome=entry-ended&revisionStatus=final&currentRevision=1&inventorySection=results`;
const finalExportsPath = finalResultsPath.replace("inventorySection=results", "inventorySection=exports");
const archivedExport = encodeURIComponent(JSON.stringify([{
  id: "export-r1-pdf",
  revision: 1,
  format: "PDF",
  scopeLabel: "Inventário completo",
  modules: ["Identificação", "Produção", "Insumos", "Resultados", "Metodologia", "Rastreabilidade"],
  createdAt: "Gerado nesta sessão",
}]));
const archivedRevisionSnapshot = {
  inventory: {
    name: "Inventário demonstrativo",
    startDate: "2026-01-01",
    endDate: "2026-12-31",
    cropScope: "all",
    specificCrop: "",
    territorialMode: "with-plots",
    selectedPlots: ["A01", "B02"],
  },
  cycles: JSON.parse(decodeURIComponent(completedPlotCycles)),
};
const revisionOneHistory = encodeURIComponent(JSON.stringify([{
  number: 1,
  status: "final",
  note: "Versão finalizada",
  snapshot: archivedRevisionSnapshot,
}]));
const finalizedRevisionHistory = encodeURIComponent(JSON.stringify([
  { number: 1, status: "final", note: "Versão finalizada", snapshot: archivedRevisionSnapshot },
  { number: 2, status: "final", note: "Corrigir o fator demonstrativo de produção", snapshot: archivedRevisionSnapshot },
]));
const draftCorrectionPath = `${finalExportsPath.replace("revisionStatus=final", "revisionStatus=draft")}&exports=${archivedExport}&revision=2&revisionBase=1&revisionHistory=${revisionOneHistory}`;
const finalizedRevisionPath = `${finalExportsPath.replace("currentRevision=1", "currentRevision=2")}&exports=${archivedExport}&revision=2&revisionNote=Corrigir%20o%20fator%20demonstrativo%20de%20produ%C3%A7%C3%A3o&revisionHistory=${finalizedRevisionHistory}`;

let server;
let browser;

async function waitForHttp(url, attempts = 50) {
  for (let attempt = 0; attempt < attempts; attempt += 1) {
    try {
      const response = await fetch(url);
      if (response.ok) return;
    } catch {
      // O processo local ainda esta iniciando.
    }
    await delay(100);
  }
  throw new Error(`Servidor nao respondeu em ${url}`);
}

function contrastRatio(first, second) {
  const luminance = (color) => {
    const channels = color.match(/\d+(?:\.\d+)?/g).slice(0, 3).map(Number).map((value) => {
      const normalized = value / 255;
      return normalized <= 0.04045 ? normalized / 12.92 : ((normalized + 0.055) / 1.055) ** 2.4;
    });
    return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
  };
  const values = [luminance(first), luminance(second)].sort((a, b) => b - a);
  return (values[0] + 0.05) / (values[1] + 0.05);
}

async function elementContrast(foregroundSelector, backgroundSelector) {
  const colors = await browser.evaluate(`({ foreground: getComputedStyle(document.querySelector(${JSON.stringify(foregroundSelector)})).color, background: getComputedStyle(document.querySelector(${JSON.stringify(backgroundSelector)})).backgroundColor })`);
  return contrastRatio(colors.foreground, colors.background);
}

async function stateContrasts(foregroundSelector, backgroundSelector, states) {
  const colors = await browser.evaluate(`(() => {
    const foreground = document.querySelector(${JSON.stringify(foregroundSelector)});
    const background = getComputedStyle(document.querySelector(${JSON.stringify(backgroundSelector)})).backgroundColor;
    return ${JSON.stringify(states)}.map((state) => {
      foreground.dataset.state = state;
      return { state, foreground: getComputedStyle(foreground).color, background };
    });
  })()`);
  return colors.map(({ state, foreground, background }) => ({ state, ratio: contrastRatio(foreground, background) }));
}

async function openBrowser() {
  const profile = await mkdtemp(path.join(tmpdir(), "agricycle-inventory-prototype-"));
  const debuggingPort = 9333;
  const chrome = spawn(CHROME_PATH, [
    "--headless=new",
    "--disable-gpu",
    "--no-first-run",
    `--user-data-dir=${profile}`,
    `--remote-debugging-port=${debuggingPort}`,
    "about:blank",
  ], { stdio: "ignore" });

  await waitForHttp(`http://${HOST}:${debuggingPort}/json/version`);
  const target = await fetch(
    `http://${HOST}:${debuggingPort}/json/new?${encodeURIComponent(BASE_URL)}`,
    { method: "PUT" },
  ).then((response) => response.json());
  const socket = new WebSocket(target.webSocketDebuggerUrl);
  await new Promise((resolve, reject) => {
    socket.addEventListener("open", resolve, { once: true });
    socket.addEventListener("error", reject, { once: true });
  });

  let nextId = 1;
  const pending = new Map();
  socket.addEventListener("message", (event) => {
    const message = JSON.parse(event.data);
    const waiter = pending.get(message.id);
    if (!waiter) return;
    pending.delete(message.id);
    if (message.error) waiter.reject(new Error(message.error.message));
    else waiter.resolve(message.result);
  });

  function command(method, params = {}) {
    const id = nextId;
    nextId += 1;
    socket.send(JSON.stringify({ id, method, params }));
    return new Promise((resolve, reject) => pending.set(id, { resolve, reject }));
  }

  await command("Runtime.enable");
  await command("Page.enable");

  async function evaluate(expression) {
    const result = await command("Runtime.evaluate", {
      expression,
      awaitPromise: true,
      returnByValue: true,
    });
    if (result.exceptionDetails) throw new Error(result.exceptionDetails.text);
    return result.result.value;
  }

  async function goto(pathname = "/") {
    await command("Page.navigate", { url: new URL(pathname, BASE_URL).href });
    await delay(140);
  }

  async function click(selector, index = 0) {
    const point = await evaluate(`(() => {
      const element = document.querySelectorAll(${JSON.stringify(selector)})[${index}];
      if (!element) return null;
      element.scrollIntoView({ block: "center", inline: "center" });
      const rect = element.getBoundingClientRect();
      return { x: rect.left + rect.width / 2, y: rect.top + rect.height / 2 };
    })()`);
    assert.ok(point, `controle nao encontrado: ${selector}[${index}]`);
    await command("Input.dispatchMouseEvent", { type: "mouseMoved", ...point });
    await command("Input.dispatchMouseEvent", { type: "mousePressed", button: "left", clickCount: 1, ...point });
    await command("Input.dispatchMouseEvent", { type: "mouseReleased", button: "left", clickCount: 1, ...point });
    await delay(90);
  }

  async function type(selector, text) {
    await click(selector);
    await command("Input.insertText", { text });
    await delay(90);
  }

  async function setValue(selector, value) {
    const changed = await evaluate(`(() => {
      const element = document.querySelector(${JSON.stringify(selector)});
      if (!element) return false;
      element.value = ${JSON.stringify(value)};
      element.dispatchEvent(new Event("input", { bubbles: true }));
      element.dispatchEvent(new Event("change", { bubbles: true }));
      return true;
    })()`);
    assert.equal(changed, true, `campo nao encontrado: ${selector}`);
    await delay(90);
  }

  async function pressKey(key) {
    const keys = {
      Enter: { key: "Enter", code: "Enter", windowsVirtualKeyCode: 13 },
      Space: { key: " ", code: "Space", windowsVirtualKeyCode: 32 },
      Tab: { key: "Tab", code: "Tab", windowsVirtualKeyCode: 9 },
      ShiftTab: { key: "Tab", code: "Tab", windowsVirtualKeyCode: 9, modifiers: 8 },
      Escape: { key: "Escape", code: "Escape", windowsVirtualKeyCode: 27 },
    };
    const descriptor = keys[key];
    assert.ok(descriptor, `tecla nao suportada: ${key}`);
    await command("Input.dispatchKeyEvent", { type: "rawKeyDown", ...descriptor });
    await command("Input.dispatchKeyEvent", { type: "keyUp", ...descriptor });
    await delay(90);
  }

  return {
    click,
    async emulateReducedMotion(reduced) {
      await command("Emulation.setEmulatedMedia", {
        media: "screen",
        features: [{ name: "prefers-reduced-motion", value: reduced ? "reduce" : "no-preference" }],
      });
      await delay(100);
    },
    evaluate,
    goto,
    pressKey,
    setValue,
    type,
    async resize(width, height) {
      await command("Emulation.setDeviceMetricsOverride", {
        width,
        height,
        deviceScaleFactor: 1,
        mobile: false,
      });
      await delay(100);
    },
    close() {
      socket.close();
      chrome.kill();
    },
  };
}

before(async () => {
  server = spawn(process.execPath, ["server.mjs"], {
    cwd: path.resolve(import.meta.dirname, ".."),
    env: { ...process.env, HOST, PORT: String(PORT) },
    stdio: "ignore",
  });
  await waitForHttp(BASE_URL);
  browser = await openBrowser();
});

beforeEach(async () => {
  if (!browser) return;
  await browser.emulateReducedMotion(false);
  await browser.goto("/");
  await browser.evaluate("localStorage.clear()");
});

after(() => {
  browser?.close();
  server?.kill();
});

afterEach(async () => {
  if (!browser) return;
  await browser.goto("/");
  await browser.resize(1440, 1000);
  await browser.evaluate("localStorage.clear()");
});

async function prepareInventoryFromProjects({ name, mode }) {
  await browser.goto("/");
  await browser.click('[data-project-id="cerrado-vivo"]');
  await browser.click('[data-farm-id="fazenda-horizonte"]');
  await browser.click('.farm-nav [data-tab="inventories"]');
  await browser.click('[data-action="new-inventory"]');
  await browser.setValue("#inventory-name", name);
  await browser.setValue("#inventory-start", "2026-01-01");
  await browser.setValue("#inventory-end", "2026-12-31");
  await browser.click('[data-action="continue-inventory-identity"]');
  await browser.click('[data-scope="all"]');
  await browser.click(`[data-mode="${mode}"]`);
  if (mode === "with-plots") await browser.click('[data-select-plot="A01"]');
  await browser.click('[data-action="continue-inventory-scope"]');
  await browser.click('[data-action="finish-inventory-preparation"]');
}

async function completeCycleThroughControls({ mode, crop, season, area, production }) {
  if (mode === "with-plots") await browser.click('[data-cycle-plot="A01"]');
  await browser.setValue("#cycle-crop", crop);
  await browser.setValue("#cycle-season", season);
  await browser.setValue("#cycle-start", "2026-01-15");
  await browser.setValue("#cycle-end", "2026-05-20");
  await browser.setValue("#cycle-area", area);
  await browser.click('[data-action="continue-cycle-identification"]');
  await browser.setValue("#cycle-production", production);
  await browser.click('[data-action="continue-cycle-production"]');
  await browser.click('[data-cycle-stage="fertilization"]');
  await browser.setValue("#cycle-input-fertilization-name", "Ureia");
  await browser.setValue("#cycle-input-fertilization-quantity", "82");
  await browser.click('[data-action="continue-cycle-inputs"]');
  await browser.click('[data-action="complete-cycle"]');
  await browser.click('[data-action="end-cycle-entry"]');
}

test("Assistente tecnico navega de Projetos ate o ambiente isolado da Fazenda", async () => {
  await browser.goto();
  assert.match(await browser.evaluate("document.body.innerText"), /Projetos/);

  await browser.click('[data-project-id="cerrado-vivo"]');
  assert.match(await browser.evaluate("document.body.innerText"), /Fazendas do projeto/);
  assert.match(await browser.evaluate("document.body.innerText"), /Fazenda Horizonte/);

  await browser.click('[data-farm-id="fazenda-horizonte"]');
  const farmText = await browser.evaluate("document.body.innerText");
  assert.match(farmText, /Visão geral/);
  assert.match(farmText, /Inventários/);
  assert.match(farmText, /Talhões/);
  assert.match(farmText, /Cerrado Vivo/);
  assert.match(farmText, /Fazenda Horizonte/);
});

test("Novo Inventario abre uma preparacao curta e valida identificacao e periodo", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories");
  await browser.click('[data-action="new-inventory"]');

  assert.match(await browser.evaluate("location.search"), /screen=inventory-preparation/);
  assert.match(await browser.evaluate("document.body.innerText"), /Preparar novo Invent/);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#inventory-name'))"), true);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#inventory-start'))"), true);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#inventory-end'))"), true);

  await browser.click('[data-action="continue-inventory-identity"]');
  const errors = await browser.evaluate("document.querySelector('.form-errors').innerText");
  assert.match(errors, /Informe um nome/);
  assert.match(errors, /Informe a data inicial/);
  assert.match(errors, /Informe a data final/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "inventory-name");
});

test("preparacao rejeita intervalo com data final anterior a inicial", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories");
  await browser.click('[data-action="new-inventory"]');
  await browser.setValue("#inventory-name", "Inventario com intervalo invalido");
  await browser.setValue("#inventory-start", "2026-12-31");
  await browser.setValue("#inventory-end", "2026-01-01");
  await browser.click('[data-action="continue-inventory-identity"]');

  assert.match(await browser.evaluate("document.querySelector('.form-errors').innerText"), /data final deve ser posterior/);
  assert.match(await browser.evaluate("location.search"), /step=identity/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "inventory-end");
});

test("deep link incompleto nao contorna campos obrigatorios da preparacao", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&mode=without-plots");
  assert.match(await browser.evaluate("location.search"), /screen=inventory-preparation/);
  assert.match(await browser.evaluate("location.search"), /step=identity/);
  const errors = await browser.evaluate("document.querySelector('.form-errors').innerText");
  assert.match(errors, /Informe um nome/);
  assert.match(errors, /Informe a data inicial/);
  assert.match(errors, /Informe a data final/);
});

test("preparacao alterna abrangencia e modos com e sem Talhoes", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories");
  await browser.click('[data-action="new-inventory"]');
  await browser.setValue("#inventory-name", "Inventario demonstrativo 2026");
  await browser.setValue("#inventory-start", "2026-01-01");
  await browser.setValue("#inventory-end", "2026-12-31");
  await browser.click('[data-action="continue-inventory-identity"]');

  assert.match(await browser.evaluate("location.search"), /step=scope/);
  assert.match(await browser.evaluate("document.body.innerText"), /Todas as culturas/);
  assert.match(await browser.evaluate("document.body.innerText"), /Uma cultura espec/);

  await browser.click('[data-scope="specific"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#specific-crop'))"), true);

  await browser.click('[data-mode="without-plots"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.plot-selection'))"), false);
  assert.match(await browser.evaluate("document.body.innerText"), /diretamente na Fazenda/);

  await browser.click('[data-mode="with-plots"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.plot-selection'))"), true);
  assert.match(await browser.evaluate("document.querySelector('.plot-selection').innerText"), /A01/);
  assert.match(await browser.evaluate("document.querySelector('.plot-selection').innerText"), /D04/);
});

test("Assistente seleciona Talhoes persistentes e cadastra um ausente sem abandonar a preparacao", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories&screen=inventory-preparation&step=scope&mode=with-plots");
  await browser.click('[data-select-plot="A01"]');
  assert.equal(await browser.evaluate("document.querySelector('[data-select-plot=\"A01\"]').classList.contains('selected')"), true);

  await browser.click('[data-action="add-plot-inline"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#new-plot-code'))"), true);
  await browser.setValue("#new-plot-code", "E05");
  await browser.setValue("#new-plot-name", "Capao novo");
  await browser.setValue("#new-plot-area", "96");
  await browser.click('[data-action="save-plot-inline"]');

  const selectionText = await browser.evaluate("document.querySelector('.plot-selection').innerText");
  assert.match(selectionText, /E05/);
  assert.match(selectionText, /Capao novo/);
  assert.equal(await browser.evaluate("document.querySelector('[data-select-plot=\"E05\"]').classList.contains('selected')"), true);
  assert.match(await browser.evaluate("location.search"), /screen=inventory-preparation/);
  assert.match(await browser.evaluate("location.search"), /customPlots=/);

  const deepLink = await browser.evaluate("location.pathname + location.search");
  await browser.goto(deepLink);
  assert.match(await browser.evaluate("document.querySelector('.plot-selection').innerText"), /E05/);
  assert.match(await browser.evaluate("document.querySelector('.plot-selection').innerText"), /Capao novo/);
  assert.equal(await browser.evaluate("document.querySelector('[data-select-plot=\"E05\"]').classList.contains('selected')"), true);
});

test("deep link rejeita Talhao que nao pertence a Fazenda", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=scope&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=ZZZ");
  await browser.click('[data-action="continue-inventory-scope"]');
  assert.match(await browser.evaluate("document.querySelector('.form-errors').innerText"), /ZZZ/);
  assert.match(await browser.evaluate("document.querySelector('.form-errors').innerText"), /não pertence/);
  assert.match(await browser.evaluate("location.search"), /step=scope/);
});

test("modo com Talhoes confere contexto uma vez e inicia o primeiro Ciclo produtivo", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories&screen=inventory-preparation&step=scope&mode=with-plots&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all");
  await browser.click('[data-select-plot="A01"]');
  await browser.click('[data-action="continue-inventory-scope"]');

  assert.match(await browser.evaluate("location.search"), /step=context/);
  const contextText = await browser.evaluate("document.body.innerText");
  assert.match(contextText, /Contexto ambiental regional/);
  assert.match(contextText, /Campo Novo do Parecis/);
  assert.equal(await browser.evaluate("document.querySelectorAll('[data-regional-context]').length"), 1);

  await browser.click('[data-action="toggle-environment-adjustment"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#adjusted-precipitation'))"), true);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#adjusted-soil-ph-A01'))"), true);
  await browser.setValue("#adjusted-precipitation", "1740");
  await browser.setValue("#adjusted-soil-ph-A01", "5.6");
  await browser.click('[data-action="finish-inventory-preparation"]');

  assert.match(await browser.evaluate("location.search"), /screen=first-cycle/);
  const cycleText = await browser.evaluate("document.body.innerText");
  assert.match(cycleText, /Primeiro Ciclo produtivo/);
  assert.match(cycleText, /A01/);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#cycle-crop'))"), true);
  assert.match(await browser.evaluate("location.search"), /inventory=Inventario/);
  assert.match(await browser.evaluate("location.search"), /plots=A01/);
  assert.match(await browser.evaluate("location.search"), /soil_A01=5.6/);
});

test("solo ajusta quatro atributos no nivel territorial e o Ciclo reutiliza esse contexto", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=context&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&adjust=1");

  for (const field of ["ph", "clay", "carbon", "erodibility"]) {
    assert.equal(await browser.evaluate(`Boolean(document.querySelector('#adjusted-soil-${field}-A01'))`), true);
    assert.equal(await browser.evaluate(`Boolean(document.querySelector('#adjusted-soil-${field}-B02'))`), true);
  }
  await browser.setValue("#adjusted-soil-ph-A01", "5.6");
  await browser.setValue("#adjusted-soil-clay-A01", "58");
  await browser.setValue("#adjusted-soil-carbon-A01", "1.8");
  await browser.setValue("#adjusted-soil-erodibility-A01", "0.021");
  assert.match(await browser.evaluate("location.search"), /soil_A01=5.6/);
  assert.match(await browser.evaluate("location.search"), /clay_A01=58/);
  assert.match(await browser.evaluate("location.search"), /carbon_A01=1.8/);
  assert.match(await browser.evaluate("location.search"), /erodibility_A01=0.021/);

  await browser.click('[data-action="finish-inventory-preparation"]');
  await browser.click('[data-cycle-plot="A01"]');
  const plotSoilContext = await browser.evaluate("document.querySelector('.cycle-soil-context').innerText");
  assert.match(plotSoilContext, /Solo reutilizado do Talh.o A01/i);
  assert.match(plotSoilContext, /pH\s+5,6/i);
  assert.match(plotSoilContext, /Argila\s+58%/i);
  assert.match(plotSoilContext, /Carbono org.nico\s+1,8%/i);
  assert.match(plotSoilContext, /Erodibilidade\s+0,021/i);
  assert.equal(await browser.evaluate("document.querySelectorAll('[data-cycle-field=\"precipitation\"], [data-cycle-field=\"climate\"]').length"), 0);

  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=context&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=without-plots&adjust=1");
  for (const field of ["ph", "clay", "carbon", "erodibility"]) {
    assert.equal(await browser.evaluate(`Boolean(document.querySelector('#adjusted-soil-${field}'))`), true);
  }
  assert.equal(await browser.evaluate("document.querySelectorAll('[id^=\"adjusted-soil-ph-\"]').length"), 0);
  await browser.setValue("#adjusted-soil-ph", "5.2");
  await browser.setValue("#adjusted-soil-clay", "46");
  await browser.setValue("#adjusted-soil-carbon", "2.1");
  await browser.setValue("#adjusted-soil-erodibility", "0.018");
  await browser.click('[data-action="finish-inventory-preparation"]');

  const inventorySoilContext = await browser.evaluate("document.querySelector('.cycle-soil-context').innerText");
  assert.match(inventorySoilContext, /Solo reutilizado do Invent.rio/i);
  assert.match(inventorySoilContext, /Argila\s+46%/i);
  assert.doesNotMatch(inventorySoilContext, /Talh.o/i);
});

test("deep link preserva modo sem Talhoes ate o primeiro Ciclo ligado a Fazenda", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories&screen=inventory-preparation&step=scope&mode=without-plots&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all");
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.plot-selection'))"), false);
  assert.match(await browser.evaluate("document.body.innerText"), /diretamente na Fazenda/);

  await browser.click('[data-action="continue-inventory-scope"]');
  assert.match(await browser.evaluate("location.search"), /mode=without-plots/);
  assert.match(await browser.evaluate("location.search"), /step=context/);
  await browser.click('[data-action="finish-inventory-preparation"]');

  assert.match(await browser.evaluate("location.search"), /screen=first-cycle/);
  assert.match(await browser.evaluate("location.search"), /mode=without-plots/);
  const cycleTerritory = await browser.evaluate("document.querySelector('.cycle-territory').innerText");
  assert.match(cycleTerritory, /sem Talh/);
  assert.match(cycleTerritory, /diretamente/);
  assert.doesNotMatch(cycleTerritory, /A01/);

  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&mode=without-plots&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all");
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /sem Talh/);

  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&mode=without-plots&inventory=Soja%202026&start=2026-01-01&end=2026-12-31&scope=specific&crop=Soja");
  assert.equal(await browser.evaluate("document.querySelectorAll('#cycle-crop option').length"), 1);
  assert.equal(await browser.evaluate("document.querySelector('#cycle-crop').value"), "Soja");
});

test("modo sem Talhoes inicia o Ciclo diretamente na Fazenda sem camada territorial", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=without-plots&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=420");

  const identificationText = await browser.evaluate("document.querySelector('.cycle-shell').innerText");
  assert.match(identificationText, /diretamente (?:à|a) Fazenda/);
  assert.match(identificationText, /toda a (?:á|a)rea produtiva considerada/);
  assert.match(identificationText, /sem rateio autom.tico/);
  assert.equal(await browser.evaluate("document.querySelectorAll('[data-cycle-plot]').length"), 0);

  await browser.click('[data-action="continue-cycle-identification"]');
  const productionText = await browser.evaluate("document.querySelector('.cycle-shell').innerText");
  assert.doesNotMatch(productionText, /Talh.o escolhido/);
  assert.match(productionText, /Fazenda Horizonte/);
});

test("troca tardia de modo exige confirmacao e reinicia conteudo dependente", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=scope&mode=with-plots");
  await browser.click('[data-select-plot="A01"]');
  await browser.click('[data-action="simulate-dependent-data"]');
  assert.match(await browser.evaluate("location.search"), /started=1/);

  await browser.click('[data-mode="without-plots"]');
  const dialogText = await browser.evaluate("document.querySelector('[role=\"dialog\"]').innerText");
  assert.match(dialogText, /Trocar o modo territorial/);
  assert.match(dialogText, /reiniciado/);

  await browser.click('[data-action="cancel-mode-change"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.plot-selection'))"), true);
  await browser.click('[data-mode="without-plots"]');
  await browser.click('[data-action="confirm-mode-change"]');

  assert.match(await browser.evaluate("location.search"), /mode=without-plots/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /started=1/);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.plot-selection'))"), false);
  assert.match(await browser.evaluate("document.body.innerText"), /dependente foi reiniciado/i);
});

test("troca de modo apos Ciclo real exige confirmacao e reinicia os Ciclos", async () => {
  await browser.goto(withoutPlotsCompletedCyclePath);
  await browser.click('[data-action="add-cycle-to-farm"]');
  await browser.click('[data-action="review-inventory-preparation"]');
  await browser.click('[data-action="back-to-inventory-scope"]');
  await browser.click('[data-mode="with-plots"]');

  assert.equal(await browser.evaluate("Boolean(document.querySelector('[role=\"dialog\"]'))"), true);
  assert.match(await browser.evaluate("location.search"), /completedCycles=/);
  await browser.click('[data-action="confirm-mode-change"]');
  assert.match(await browser.evaluate("location.search"), /mode=with-plots/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /completedCycles|cycleNumber|cycleProduction/);

  await browser.click('[data-select-plot="A01"]');
  await browser.click('[data-action="continue-inventory-scope"]');
  await browser.click('[data-action="finish-inventory-preparation"]');
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /N.o iniciado/);
  assert.equal(await browser.evaluate("document.querySelector('.completed-cycles')"), null);
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /Escolha um Talh.o participante/);
});

test("reinicio tardio limpa solo especifico do modo sem Talhoes", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=context&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=without-plots");
  await browser.click('[data-action="toggle-environment-adjustment"]');
  await browser.setValue("#adjusted-soil-ph", "5.2");
  assert.match(await browser.evaluate("location.search"), /soil=5.2/);

  await browser.click('[data-action="back-to-inventory-scope"]');
  await browser.click('[data-action="simulate-dependent-data"]');
  await browser.click('[data-mode="with-plots"]');
  await browser.click('[data-action="confirm-mode-change"]');
  assert.doesNotMatch(await browser.evaluate("location.search"), /soil=5.2/);

  await browser.click('[data-mode="without-plots"]');
  await browser.click('[data-action="continue-inventory-scope"]');
  assert.equal(await browser.evaluate("document.querySelector('#adjusted-soil-ph').value"), "");
});

test("controles auxiliares da preparacao respondem a cliques reais de ponteiro", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories");
  await browser.click('[data-action="new-inventory"]');
  await browser.click('[data-action="cancel-inventory-preparation"]');
  assert.doesNotMatch(await browser.evaluate("location.search"), /screen=/);

  await browser.click('[data-action="new-inventory"]');
  await browser.setValue("#inventory-name", "Inventario controles 2026");
  await browser.setValue("#inventory-start", "2026-01-01");
  await browser.setValue("#inventory-end", "2026-12-31");
  await browser.click('[data-action="continue-inventory-identity"]');
  await browser.click('[data-action="back-to-inventory-identity"]');
  assert.match(await browser.evaluate("location.search"), /step=identity/);
  await browser.click('[data-action="continue-inventory-identity"]');

  await browser.click('[data-action="add-plot-inline"]');
  await browser.click('[data-action="cancel-plot-inline"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#new-plot-code'))"), false);
  await browser.click('[data-action="simulate-dependent-data"]');
  await browser.click('[data-action="clear-dependent-data"]');
  assert.doesNotMatch(await browser.evaluate("location.search"), /started=1/);

  await browser.click('[data-select-plot="A01"]');
  await browser.click('[data-action="continue-inventory-scope"]');
  await browser.click('[data-action="toggle-environment-adjustment"]');
  await browser.click('[data-action="toggle-environment-adjustment"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#adjusted-precipitation'))"), false);
  await browser.click('[data-action="back-to-inventory-scope"]');
  await browser.click('[data-action="continue-inventory-scope"]');
  await browser.click('[data-action="finish-inventory-preparation"]');
  await browser.click('[data-action="review-inventory-preparation"]');
  assert.match(await browser.evaluate("location.search"), /step=context/);
});

test("Ciclo com Talhoes exige recorte participante", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02");

  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /Escolha um Talh.o participante/);
  await browser.click('[data-action="continue-cycle-identification"]');
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /Escolha o Talh.o deste Ciclo/);

  await browser.click('[data-cycle-plot="A01"]');
  assert.match(await browser.evaluate("location.search"), /cyclePlot=A01/);
});

test("Ciclo orienta datas fora do periodo do Inventario", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cyclePlot=B02&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2025-12-15&cycleEnd=2026-04-10&cycleArea=120");
  await browser.click('[data-action="continue-cycle-identification"]');

  const guidance = await browser.evaluate("document.querySelector('.cycle-period-guidance').innerText");
  assert.match(guidance, /fora do per.odo do Invent.rio/);
  assert.match(guidance, /Ajuste as datas do Ciclo/);
  assert.match(guidance, /amplie o per.odo do Invent.rio/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "cycle-start");
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);

  await browser.setValue("#cycle-start", "2026-01-15");
  await browser.click('[data-action="continue-cycle-identification"]');
  assert.match(await browser.evaluate("location.search"), /cycleStep=production/);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#cycle-production'))"), true);
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /B02/);
});

test("area do Ciclo rejeita texto nao numerico", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=abc");
  await browser.click('[data-action="continue-cycle-identification"]');

  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /valor num.rico maior que zero/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "cycle-area");
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);
});

test("deep link do Ciclo rejeita Talhao fora do escopo", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01&cyclePlot=B02&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180");
  await browser.click('[data-action="continue-cycle-identification"]');
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /B02 n.o participa deste Invent.rio/);
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);
});

test("deep link nao aceita conclusao incompleta", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01&cycleStep=conclusion&cycleStatus=completed");
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.cycle-completed'))"), false);
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /Escolha o Talh.o deste Ciclo/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /cycleStatus=completed/);
});

test("deep link nao aceita resultado sem conclusao explicita", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleProduction=612&cycleStep=conclusion&cycleOutcome=entry-ended`);

  assert.equal(await browser.evaluate("Boolean(document.querySelector('.cycle-outcome'))"), false);
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /Conclua o Ciclo explicitamente/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /cycleOutcome/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /Em preenchimento/);
});

test("deep link rejeita cultura fora da abrangencia do Inventario", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=specific&crop=Soja&mode=with-plots&plots=A01&cyclePlot=A01&cycleCrop=Milho&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180");
  await browser.click('[data-action="continue-cycle-identification"]');

  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /cultura inclu.da na abrang.ncia/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "cycle-crop");
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);
});

test("percurso local registra producao e insumos e conclui o Ciclo explicitamente", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleStep=production`);

  assert.equal(await browser.evaluate("Boolean(document.querySelector('#cycle-production'))"), true);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#cycle-productivity'))"), true);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('#cycle-moisture'))"), true);
  await browser.setValue("#cycle-production", "612");
  await browser.click('[data-action="continue-cycle-production"]');

  assert.match(await browser.evaluate("location.search"), /cycleStep=inputs/);
  const inventoryNav = await browser.evaluate("document.querySelector('.inventory-local-nav').innerText");
  assert.doesNotMatch(inventoryNav, /Opera..es agr.colas/);
  assert.doesNotMatch(inventoryNav, /Qualidade dos dados/);
  assert.deepEqual(await browser.evaluate("[...document.querySelectorAll('.inventory-local-nav button')].map((button) => button.innerText)"), ["Visão geral", "Ciclos produtivos", "Resultados", "Exportações"]);
  assert.match(await browser.evaluate("document.querySelector('.cycle-step-content').innerText"), /Etapas agr.colas realizadas/);

  await browser.click('[data-cycle-stage="planting"]');
  await browser.click('[data-cycle-stage="fertilization"]');
  await browser.click('[data-cycle-stage="crop-protection"]');
  await browser.setValue("#cycle-input-fertilization-name", "Ureia");
  await browser.setValue("#cycle-input-fertilization-quantity", "82");
  await browser.click('[data-action="continue-cycle-inputs"]');

  assert.match(await browser.evaluate("location.search"), /cycleStep=conclusion/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /Em preenchimento/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-summary').innerText"), /612 t/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-summary').innerText"), /Ureia/);
  await browser.click('[data-action="complete-cycle"]');

  assert.match(await browser.evaluate("location.search"), /cycleStatus=completed/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /Conclu.do/);
  const completedText = await browser.evaluate("document.querySelector('.cycle-completed').innerText");
  assert.match(completedText, /Ciclo produtivo conclu.do/);
  assert.match(completedText, /Adicionar outro ciclo neste Talh.o/);
  assert.match(completedText, /Pr.ximo Talh.o/);
  assert.match(completedText, /Encerrar o cadastro/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /cycleProductivity|cycleMoisture/);
});

test("Etapas agricolas selecionadas permitem manter varios insumos sem blocos cenograficos", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleProduction=612&cycleStep=inputs`);

  const stages = await browser.evaluate("[...document.querySelectorAll('[data-cycle-stage]')].map((element) => element.innerText)");
  assert.equal(stages.length, 7);
  for (const label of ["Correção", "Plantio ou semeadura", "Fertilização", "Irrigação", "Defensivos", "Colheita", "Transporte interno"]) {
    assert.equal(stages.some((stage) => stage.includes(label)), true, `Etapa ausente: ${label}`);
  }
  assert.equal(await browser.evaluate("document.querySelectorAll('.cycle-input-group').length"), 0);

  await browser.click('[data-cycle-stage="irrigation"]');
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-cycle-input-stage-group="irrigation"] .cycle-input-row').length`), 1);
  assert.equal(await browser.evaluate("document.querySelectorAll('.cycle-input-group').length"), 1);

  await browser.setValue("#cycle-input-irrigation-name", "Energia elétrica");
  await browser.setValue("#cycle-input-irrigation-quantity", "148");
  await browser.click('[data-add-stage-input="irrigation"]');
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-cycle-input-stage-group="irrigation"] .cycle-input-row').length`), 2);
  await browser.setValue("#cycle-input-irrigation-name-2", "Água captada");
  await browser.setValue("#cycle-input-irrigation-quantity-2", "960");

  await browser.click('[data-remove-stage-input="irrigation"][data-stage-input-index="0"]');
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-cycle-input-stage-group="irrigation"] .cycle-input-row').length`), 1);
  assert.equal(await browser.evaluate("document.querySelector('#cycle-input-irrigation-name').value"), "Água captada");
  assert.match(await browser.evaluate("location.search"), /cycleStageInputs=/);
});

test("copia de Etapa exige destinos explicitos e cada copia permanece independente", async () => {
  await browser.goto(`/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedSoyCycle}&cycleNumber=2&cyclePlot=A01&cycleCrop=Milho&cycleSeason=Safrinha%202026&cycleStart=2026-06-01&cycleEnd=2026-09-30&cycleArea=180&cycleProduction=540&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleQuantity_fertilization=82&cycleStep=inputs`);

  await browser.click('[data-copy-stage="fertilization"]');
  const copyPanel = await browser.evaluate("document.querySelector('.stage-copy-panel').innerText");
  assert.match(copyPanel, /Ciclo 01/);
  assert.match(copyPanel, /Talh.o B02/);
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="confirm-stage-copy"]').disabled`), true);

  await browser.click('[data-copy-destination="cycle:1"]');
  assert.equal(await browser.evaluate(`document.querySelector('[data-copy-destination="cycle:1"]').getAttribute('aria-pressed')`), "true");
  await browser.click('[data-copy-destination="plot:B02"]');
  assert.deepEqual(await browser.evaluate("[...document.querySelectorAll('[data-copy-destination][aria-pressed=true]')].map((element) => element.dataset.copyDestination)"), ["cycle:1", "plot:B02"]);
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="confirm-stage-copy"]').disabled`), false);
  await browser.click('[data-action="confirm-stage-copy"]');

  assert.equal(await browser.evaluate("document.querySelectorAll('[data-stage-copy-record]').length"), 2);
  assert.equal(await browser.evaluate(`document.querySelector('[data-stage-copy-record="fertilization:cycle:1"] [data-stage-copy-input-name="0"]').value`), "Ureia");
  assert.equal(await browser.evaluate(`document.querySelector('[data-stage-copy-record="fertilization:plot:B02"] [data-stage-copy-input-name="0"]').value`), "Ureia");
  assert.match(await browser.evaluate(`document.querySelector('[data-completed-cycle="1"]').innerText`), /Ureia/);

  await browser.setValue('[data-stage-copy-record="fertilization:cycle:1"] [data-stage-copy-input-name="0"]', "Nitrato de amônio");
  assert.equal(await browser.evaluate("document.querySelector('#cycle-input-fertilization-name').value"), "Ureia");
  assert.equal(await browser.evaluate(`document.querySelector('[data-stage-copy-record="fertilization:plot:B02"] [data-stage-copy-input-name="0"]').value`), "Ureia");
  assert.match(await browser.evaluate(`document.querySelector('[data-completed-cycle="1"]').innerText`), /Nitrato de am.nio/);
  assert.match(await browser.evaluate("location.search"), /stageCopies=/);
});

test("copia pendente de Talhao entra no proximo Ciclo selecionado nesse destino", async () => {
  await browser.goto(`/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cycleNumber=3&cyclePlot=A01&cycleStep=identification&stageCopies=${pendingFertilizationCopy}`);

  await browser.click('[data-cycle-plot="B02"]');
  assert.match(await browser.evaluate("new URLSearchParams(location.search).get('cycleStages')"), /fertilization/);
  assert.equal(await browser.evaluate("JSON.parse(new URLSearchParams(location.search).get('cycleStageInputs')).fertilization[0].name"), "Ureia");
  assert.equal(await browser.evaluate("JSON.parse(new URLSearchParams(location.search).get('stageCopies') ?? '[]').some((copy) => copy.destinationType === 'plot' && copy.destinationId === 'B02')"), false);
});

test("salvamento automatico reabre o mesmo Ciclo e a mesma subsecao", async () => {
  await browser.goto("/");
  await browser.evaluate("localStorage.clear()");
  await browser.goto(`${identifiedCyclePath}&cycleNumber=2&cycleProduction=612&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleQuantity_fertilization=82&cycleStep=inputs`);

  await browser.setValue("#cycle-input-fertilization-name", "Nitrato de amônio");
  await browser.evaluate("new Promise((resolve) => setTimeout(resolve, 320))");
  assert.match(await browser.evaluate("document.querySelector('#autosave-indicator').innerText"), /Salvo/);

  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte");
  const resumeText = await browser.evaluate("document.querySelector('.resume-panel').innerText");
  assert.match(resumeText, /Ciclo 02/);
  assert.match(resumeText, /Insumos/);
  await browser.click('[data-action="resume-saved-inventory"]');

  assert.match(await browser.evaluate("location.search"), /cycleNumber=2/);
  assert.match(await browser.evaluate("location.search"), /cycleStep=inputs/);
  assert.equal(await browser.evaluate("document.querySelector('#cycle-input-fertilization-name').value"), "Nitrato de amônio");
  await browser.evaluate("localStorage.clear()");
});

test("autosave preserva a ultima edicao mesmo ao sair antes do debounce", async () => {
  await browser.goto("/");
  await browser.evaluate("localStorage.clear()");
  await browser.goto(`${identifiedCyclePath}&cycleProduction=612&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleStep=inputs`);

  await browser.setValue("#cycle-input-fertilization-name", "Ureia de saída rápida");
  await browser.click('[data-route="farm"]');
  await browser.evaluate("new Promise((resolve) => setTimeout(resolve, 320))");
  await browser.click('[data-tab="overview"]');
  assert.match(await browser.evaluate("document.querySelector('.resume-panel').innerText"), /Insumos/);
  await browser.click('[data-action="resume-saved-inventory"]');
  assert.equal(await browser.evaluate("document.querySelector('#cycle-input-fertilization-name').value"), "Ureia de saída rápida");
  await browser.evaluate("localStorage.clear()");
});

test("falha do armazenamento local e anunciada no indicador discreto", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleProduction=612&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleStep=inputs`);
  await browser.evaluate("window.__originalStorageSetItem = Storage.prototype.setItem; Storage.prototype.setItem = () => { throw new Error('quota simulada'); }");
  try {
    await browser.setValue("#cycle-input-fertilization-name", "Ureia");
    await browser.evaluate("new Promise((resolve) => setTimeout(resolve, 320))");
    assert.match(await browser.evaluate("document.querySelector('#autosave-indicator').innerText"), /Falha ao salvar/);
  } finally {
    await browser.evaluate("if (window.__originalStorageSetItem) { Storage.prototype.setItem = window.__originalStorageSetItem; delete window.__originalStorageSetItem; }");
  }
});

test("indicador de autosave mantem contraste legivel nas superficies clara e escura", async () => {
  const surfaces = [
    ["/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=identity", ".preparation-autosave .autosave-indicator", "body"],
    [identifiedCyclePath, ".inventory-header .autosave-indicator", ".inventory-header"],
  ];
  for (const [path, indicatorSelector, surfaceSelector] of surfaces) {
    await browser.goto(path);
    const contrasts = await stateContrasts(indicatorSelector, surfaceSelector, ["idle", "saving", "saved", "error"]);
    assert.equal(contrasts.every(({ ratio }) => ratio >= 4.5), true, JSON.stringify(contrasts));
  }
});

test("Ciclo com identificacao preenchida usa estado em preenchimento no cabecalho", async () => {
  await browser.goto(identifiedCyclePath);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /Em preenchimento/);
});

test("Visao geral mostra estados e retoma o Ciclo em preenchimento sem ser obrigatoria", async () => {
  await browser.goto(`/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedSoyCycle}&cycleNumber=2&cyclePlot=A01&cycleCrop=Milho&cycleSeason=Safrinha%202026&cycleStart=2026-06-01&cycleEnd=2026-09-30&cycleArea=180&cycleProduction=540&cycleStep=inputs&inventorySection=overview`);

  const overview = await browser.evaluate("document.querySelector('.inventory-overview').innerText.replace(/\\s+/g, ' ')");
  assert.match(overview, /1 conclu.do/);
  assert.match(overview, /1 em preenchimento/);
  assert.match(overview, /1 n.o iniciado/);
  assert.match(overview, /Ciclo 01[\s\S]*Conclu.do/i);
  assert.match(overview, /Ciclo 02[\s\S]*Em preenchimento/i);
  assert.match(overview, /Talh.o B02[\s\S]*N.o iniciado/i);

  try {
    await browser.click('[data-action="resume-current-cycle"]');
    assert.equal(await browser.evaluate("new URLSearchParams(location.search).has('inventorySection')"), false);
    assert.match(await browser.evaluate("location.search"), /cycleStep=inputs/);
    assert.equal(await browser.evaluate("Boolean(document.querySelector('#cycle-step-title'))"), true);
    assert.equal(await browser.evaluate("document.activeElement.id"), "cycle-step-title");

    await browser.click('[data-inventory-section="overview"]');
    assert.match(await browser.evaluate("location.search"), /inventorySection=overview/);
    for (const [width, height] of [[1440, 1000], [760, 900], [560, 900]]) {
      await browser.resize(width, height);
      const layout = await browser.evaluate(`(() => {
        const card = document.querySelector('[data-progress-entry="cycle-2"]');
        const cardRect = card.getBoundingClientRect();
        const actions = [...card.querySelectorAll('button')].map((button) => {
          const rect = button.getBoundingClientRect();
          return { left: rect.left, right: rect.right };
        });
        return {
          innerWidth: window.innerWidth,
          scrollWidth: document.documentElement.scrollWidth,
          card: { left: cardRect.left, right: cardRect.right },
          actions,
        };
      })()`);
      assert.equal(layout.scrollWidth <= layout.innerWidth, true, `Visão geral transbordou em ${width}px`);
      assert.equal(layout.card.left >= 0 && layout.card.right <= layout.innerWidth, true, `cartão ficou fora do viewport em ${width}px`);
      assert.equal(layout.actions.every((action) => action.left >= layout.card.left && action.right <= layout.card.right), true, `ações ficaram fora do cartão em ${width}px`);
    }
  } finally {
    await browser.resize(1440, 1000);
    await browser.evaluate("localStorage.clear()");
  }
});

test("atalho de pendencia abre o primeiro campo obrigatorio ausente", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&inventorySection=overview");

  await browser.click('[data-action="resolve-cycle-pending"]');

  assert.equal(await browser.evaluate("new URLSearchParams(location.search).has('inventorySection')"), false);
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /Escolha o Talh.o/);
  assert.equal(await browser.evaluate("document.activeElement.dataset.cyclePlot"), "A01");
});

test("Resultados parciais ficam acessiveis e explicam ciclos incluidos e pendencias", async () => {
  await browser.goto(partialResultsPath);

  const results = await browser.evaluate("document.querySelector('.inventory-results').innerText");
  assert.match(results, /Resultado parcial/);
  assert.match(results, /1 Ciclo conclu.do inclu.do/);
  assert.match(results, /pend.ncia/);
  assert.match(results, /Fazenda Horizonte/);
  assert.match(results, /2026-01-01 a 2026-12-31/);
  assert.equal(await browser.evaluate("document.querySelector('.inventory-results').dataset.resultState"), "partial");
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="preview-final-report"]').disabled`), true);
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="preview-icv"]').disabled`), true);
  assert.equal(await browser.evaluate(`document.querySelector('[data-inventory-section="results"]').getAttribute('aria-current')`), "page");
  assert.equal(await browser.evaluate("document.querySelector('.result-global-plot-sidebar')"), null);
});

test("drilldowns de Resultados abrem cultura Talhao e Ciclo por ponteiro e teclado", async () => {
  await browser.goto(partialResultsPath);

  await browser.click('[data-result-crop="Soja"] > summary');
  assert.match(await browser.evaluate(`document.querySelector('[data-result-crop="Soja"]').innerText`), /Ciclo 01/);
  await browser.evaluate(`document.querySelector('[data-result-crop="Soja"] > summary').focus()`);
  await browser.pressKey("Enter");
  assert.equal(await browser.evaluate(`document.querySelector('[data-result-crop="Soja"]').open`), false);
  await browser.pressKey("Space");
  assert.equal(await browser.evaluate(`document.querySelector('[data-result-crop="Soja"]').open`), true);
  await browser.click('[data-result-plot="A01"] > summary');
  assert.match(await browser.evaluate(`document.querySelector('[data-result-plot="A01"]').innerText`), /Ciclo 01/);
});

test("navegacao local de Resultados preserva o foco no destino ativo", async () => {
  await browser.goto(partialResultsPath);
  await browser.click('[data-inventory-section="cycles"]');
  await browser.click('[data-inventory-section="results"]');
  assert.equal(await browser.evaluate("document.activeElement.dataset.inventorySection"), "results");
});

test("Resultados consolidados destravam relatorio e ICV com drilldown por cultura Talhao e Ciclo", async () => {
  await browser.goto(finalResultsPath);

  const results = await browser.evaluate("document.querySelector('.inventory-results').innerText");
  assert.match(results, /Resultado consolidado/);
  assert.doesNotMatch(results, /Resultado parcial/);
  assert.match(results, /Fazenda Horizonte/);
  assert.match(results, /2026-01-01 a 2026-12-31/);
  assert.match(results, /Produ..o informada/i);
  assert.match(results, /1.152 t/);
  assert.match(results, /Indicadores demonstrativos/);
  assert.match(results, /n.o executa c.lculo de ICV/);
  assert.equal(await browser.evaluate("document.querySelector('.inventory-results').dataset.resultState"), "final");
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="preview-final-report"]').disabled`), false);
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="preview-icv"]').disabled`), false);

  await browser.click('[data-result-crop="Milho"] > summary');
  assert.match(await browser.evaluate(`document.querySelector('[data-result-crop="Milho"]').innerText`), /Ciclo 02/);
  assert.match(await browser.evaluate(`document.querySelector('[data-result-crop="Milho"]').innerText`), /318,7 t CO.e/);
  await browser.click('[data-result-plot="B02"] > summary');
  assert.match(await browser.evaluate(`document.querySelector('[data-result-plot="B02"]').innerText`), /Milho/);
});

test("previas finais tornam o fundo inerte contem Tab fecham com Escape e restauram foco", async () => {
  await browser.goto(finalResultsPath);

  await browser.click('[data-action="preview-final-report"]');
  assert.equal(await browser.evaluate("document.querySelector('.result-preview').dataset.previewType"), "report");
  assert.match(await browser.evaluate("document.querySelector('.result-preview').innerText"), /Pr.via do relat.rio consolidado/);
  assert.match(await browser.evaluate("document.querySelector('.result-preview').innerText"), /Nenhum arquivo real foi gerado/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "result-preview-title");
  assert.equal(await browser.evaluate("[...document.querySelectorAll('.inventory-results > :not(.result-preview-backdrop)')].every((element) => element.inert)"), true);
  await browser.pressKey("Tab");
  assert.equal(await browser.evaluate("document.activeElement.dataset.action"), "close-result-preview");
  await browser.pressKey("Tab");
  assert.equal(await browser.evaluate("document.activeElement.dataset.action"), "close-result-preview");
  await browser.pressKey("ShiftTab");
  assert.equal(await browser.evaluate("document.activeElement.dataset.action"), "close-result-preview");
  await browser.pressKey("Escape");
  assert.equal(await browser.evaluate("document.querySelector('.result-preview')"), null);
  assert.equal(await browser.evaluate("document.activeElement.dataset.action"), "preview-final-report");
  await browser.click('[data-action="preview-icv"]');
  assert.equal(await browser.evaluate("document.querySelector('.result-preview').dataset.previewType"), "icv");
  assert.match(await browser.evaluate("document.querySelector('.result-preview').innerText"), /Pr.via simulada do ICV/);
  await browser.click('[data-action="close-result-preview"]');
});

test("Resultados permanecem contidos nos viewports de trabalho", async () => {
  await browser.goto(finalResultsPath);
  for (const [width, height] of [[1440, 1000], [760, 900], [560, 900]]) {
    await browser.resize(width, height);
    const layout = await browser.evaluate("({ innerWidth: window.innerWidth, scrollWidth: document.documentElement.scrollWidth, resultsWidth: document.querySelector('.inventory-results').getBoundingClientRect().width })");
    assert.equal(layout.scrollWidth <= layout.innerWidth, true, `Resultados transbordaram em ${width}px`);
    assert.equal(layout.resultsWidth <= layout.innerWidth, true, `Resultados ficaram fora do viewport em ${width}px`);
  }
});

test("textos secundarios de Resultados mantem contraste minimo nas superficies usadas", async () => {
  await browser.goto(finalResultsPath);
  await browser.click('[data-result-crop="Milho"] > summary');
  const checks = [
    [".result-state span", ".result-state"],
    [".result-metrics span", ".result-metrics > div"],
    ['[data-result-crop="Milho"] > summary span', '[data-result-crop="Milho"] > summary'],
    ['[data-result-crop="Milho"] .result-cycle small', '[data-result-crop="Milho"] .result-cycle'],
  ];
  for (const [foreground, background] of checks) {
    assert.equal(await elementContrast(foreground, background) >= 4.5, true, `${foreground} sem contraste suficiente`);
  }
  await browser.click('[data-action="preview-final-report"]');
  assert.equal(await elementContrast(".result-preview-cycles small", ".result-preview-cycles > div") >= 4.5, true);
});

test("ultimo Ciclo concluido destrava o consolidado sem exigir encerramento adicional", async () => {
  await browser.goto(`/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedSoyCycle}&cycleNumber=2&cyclePlot=B02&cycleCrop=Milho&cycleSeason=Safrinha%202026&cycleStart=2026-06-01&cycleEnd=2026-09-30&cycleArea=164&cycleProduction=540&cycleStep=conclusion&cycleStatus=completed&inventorySection=results`);

  assert.equal(await browser.evaluate("document.querySelector('.inventory-results').dataset.resultState"), "final");
  assert.match(await browser.evaluate("document.querySelector('.result-state').innerText"), /Resultado consolidado/);
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="preview-final-report"]').disabled`), false);
});

test("Resultados sem Talhoes consolidam na Fazenda e escondem a camada territorial", async () => {
  await browser.goto(`${withoutPlotsCompletedCyclePath}&cycleOutcome=entry-ended&inventorySection=results`);

  const results = await browser.evaluate("document.querySelector('.inventory-results').innerText");
  assert.match(results, /Resultado consolidado/);
  assert.match(results, /ESCOPO DA LEITURA[\s\S]*Fazenda/i);
  assert.match(results, /Sem camada territorial/);
  assert.doesNotMatch(results, /Leitura por Talh.o/);
  assert.equal(await browser.evaluate("document.querySelector('[data-result-plot]')"), null);
  assert.equal(await browser.evaluate("document.querySelector('.farm-nav')"), null);
  await browser.click('[data-result-crop="Soja"] > summary');
  assert.doesNotMatch(await browser.evaluate(`document.querySelector('[data-result-crop="Soja"]').innerText`), /Talh.o A01/);
});

test("Centro de Exportacao unico gera confirmacao visual simulada para PDF e ICV", async () => {
  await browser.goto(finalExportsPath);

  assert.equal(await browser.evaluate("document.querySelectorAll('.export-center').length"), 1);
  const center = await browser.evaluate("document.querySelector('.export-center').innerText");
  assert.match(center, /PDF/);
  assert.match(center, /ICV/);
  assert.match(center, /Invent.rio completo/);
  assert.match(center, /Fazenda/);
  assert.match(center, /Cultura/);
  assert.match(center, /Talh.o/);
  assert.match(center, /Ciclo/);
  assert.equal(await browser.evaluate("document.querySelector('#export-scope').value"), "inventory");
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-export-module][aria-pressed="true"]').length`), 6);
  assert.equal(await browser.evaluate(`document.querySelector('[data-action="generate-simulated-export"]').disabled`), true);

  await browser.click('[data-export-format="icv"]');
  await browser.setValue("#export-scope", "plot:B02");
  await browser.click('[data-action="confirm-export-simulation"]');
  await browser.click('[data-action="generate-simulated-export"]');

  const result = await browser.evaluate("document.querySelector('.export-result').innerText");
  assert.match(result, /Exporta..o simulada confirmada/);
  assert.match(result, /ICV/);
  assert.match(result, /Talh.o B02/);
  assert.match(result, /Identifica..o/);
  assert.match(result, /Produ..o/);
  assert.match(result, /Insumos/);
  assert.match(result, /Resultados/);
  assert.match(result, /Metodologia/);
  assert.match(result, /Rastreabilidade/);
  assert.match(result, /Nenhum arquivo real foi gerado/);
  assert.match(await browser.evaluate("location.search"), /exports=/);
});

test("Centro de Exportacao sem Talhoes oferece apenas escopos aplicaveis", async () => {
  await browser.goto(`${withoutPlotsCompletedCyclePath}&cycleOutcome=entry-ended&inventorySection=exports`);

  const options = await browser.evaluate(`([...document.querySelectorAll('#export-scope option')].map((option) => ({ value: option.value, label: option.textContent })))`);
  assert.equal(options[0].value, "inventory");
  assert.equal(options.some((option) => option.value === "farm"), true);
  assert.equal(options.some((option) => option.value.startsWith("crop:")), true);
  assert.equal(options.some((option) => option.value.startsWith("cycle:")), true);
  assert.equal(options.some((option) => option.value.startsWith("plot:")), false);
  assert.doesNotMatch(await browser.evaluate("document.querySelector('.export-scope').innerText"), /Talh.o/);
});

test("Inventario finalizado fica somente leitura e Correcao abre nova Revisao", async () => {
  await browser.goto(finalExportsPath);

  assert.match(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Revis.o vigente 01[\s\S]*Finalizada[\s\S]*Somente leitura/);
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-revision-field]').length`), 0);
  await browser.click('[data-inventory-section="cycles"]');
  assert.match(await browser.evaluate("document.querySelector('.revision-readonly-notice').innerText"), /somente leitura/i);
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-revision-readonly="true"] button:not(:disabled), [data-revision-readonly="true"] input:not(:disabled)').length`), 0);

  await browser.click('[data-inventory-section="exports"]');
  await browser.click('[data-action="create-correction"]');
  const draftStatus = await browser.evaluate("document.querySelector('.revision-status').innerText");
  assert.match(draftStatus, /Revis.o 02[\s\S]*Rascunho/);
  assert.match(draftStatus, /Revis.o vigente 01 permanece publicada/);
  assert.match(draftStatus, /Baseada na Revis.o 01 finalizada/);
  assert.match(await browser.evaluate("location.search"), /revisionStatus=draft/);
  assert.match(await browser.evaluate("location.search"), /currentRevision=1/);
  assert.equal(await browser.evaluate(`Boolean(document.querySelector('[data-view-revision="1"]'))`), true);

  await browser.click('[data-inventory-section="cycles"]');
  assert.equal(await browser.evaluate("document.querySelector('#cycle-production').disabled"), false);
  assert.equal(await browser.evaluate("document.querySelector('#cycle-production').value"), "540");
  await browser.setValue("#cycle-production", "555");
  assert.match(await browser.evaluate("location.search"), /cycleProduction=555/);
});

test("nova Revisao so se torna vigente depois da finalizacao simulada", async () => {
  await browser.goto(draftCorrectionPath);

  assert.match(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Revis.o 02[\s\S]*Rascunho[\s\S]*Revis.o vigente 01 permanece publicada/);
  await browser.click('[data-action="finalize-revision"]');
  assert.equal(await browser.evaluate("document.activeElement.id"), "revision-note");
  await browser.setValue("#revision-note", "Corrigir o fator demonstrativo de produção");
  await browser.click('[data-action="finalize-revision"]');

  const finalStatus = await browser.evaluate("document.querySelector('.revision-status').innerText");
  assert.match(finalStatus, /Revis.o vigente 02[\s\S]*Finalizada[\s\S]*Somente leitura/);
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-revision-field]').length`), 0);
});

test("conteudo de Revisao antiga abre snapshot finalizado somente leitura", async () => {
  await browser.goto(finalizedRevisionPath);

  await browser.click('.revision-record:not([open]) > summary');
  await browser.click('[data-view-revision="1"]');
  const preview = await browser.evaluate("document.querySelector('.archived-revision-preview').innerText");
  assert.match(preview, /Conte.do da Revis.o 01/);
  assert.match(preview, /Invent.rio demonstrativo/);
  assert.match(preview, /Ciclo 01[\s\S]*Soja/);
  assert.match(preview, /Ciclo 02[\s\S]*Milho/);
  assert.match(preview, /Finalizada[\s\S]*somente leitura/i);
  assert.equal(await browser.evaluate("document.querySelector('.archived-revision-preview input, .archived-revision-preview textarea, .archived-revision-preview select')"), null);
  await browser.click('[data-action="close-revision-preview"]');
  assert.equal(await browser.evaluate("document.activeElement.dataset.viewRevision"), "1");
});

test("exportacao de Revisao antiga abre previa e restaura foco com id arbitrario", async () => {
  const unusualExport = encodeURIComponent(JSON.stringify([{
    id: 'export-r1-"pdf"]',
    revision: 1,
    format: "PDF",
    scopeLabel: "Inventário completo",
    modules: ["Identificação", "Produção"],
    createdAt: "Gerado nesta sessão",
  }]));
  await browser.goto(finalizedRevisionPath.replace(`exports=${archivedExport}`, `exports=${unusualExport}`));

  await browser.click('.revision-record:not([open]) > summary');
  assert.match(await browser.evaluate("document.querySelector('.revision-history').innerText"), /Revis.o 01[\s\S]*PDF/);
  await browser.click('[data-view-export]');
  const preview = await browser.evaluate("document.querySelector('.archived-export-preview').innerText");
  assert.match(preview, /Exporta..o PDF da Revis.o 01/);
  assert.match(preview, /Nenhum arquivo real foi gerado/);
  await browser.click('[data-action="close-export-preview"]');
  assert.equal(await browser.evaluate("document.activeElement.dataset.viewExport"), 'export-r1-"pdf"]');
});

test("historico de Revisoes responde ao teclado e exibe foco solido", async () => {
  await browser.goto(finalizedRevisionPath);

  await browser.click('.revision-record:not([open]) > summary');
  await browser.pressKey("Enter");
  assert.equal(await browser.evaluate("document.activeElement.closest('.revision-record').open"), false);
  await browser.pressKey("Space");
  assert.equal(await browser.evaluate("document.activeElement.closest('.revision-record').open"), true);
  assert.deepEqual(await browser.evaluate("({ outline: getComputedStyle(document.activeElement).outlineStyle, ring: getComputedStyle(document.activeElement).boxShadow })"), {
    outline: "solid",
    ring: "rgb(13, 52, 43) 0px 0px 0px 6px",
  });
});

test("rascunho na aba de Exportacoes permanece rascunho apos recarregar", async () => {
  const draftExportsPath = partialResultsPath.replace("inventorySection=results", "inventorySection=exports");
  await browser.goto(draftExportsPath);
  assert.match(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Revis.o 01[\s\S]*Rascunho/);
  const roundTrip = await browser.evaluate("location.pathname + location.search");
  await browser.goto(roundTrip);
  assert.match(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Revis.o 01[\s\S]*Rascunho/);
  assert.equal(await browser.evaluate("document.querySelector('[data-action=\"generate-simulated-export\"]').disabled"), true);
});

test("deep link incompleto nao pode se declarar como Revisao final vigente", async () => {
  await browser.goto(`${identifiedCyclePath}&inventorySection=exports&revisionStatus=final&currentRevision=1`);

  assert.match(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Revis.o 01[\s\S]*Rascunho/);
  assert.doesNotMatch(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Somente leitura/);
  assert.match(await browser.evaluate("location.search"), /revisionStatus=draft/);
});

test("historico ignora numero de Revisao invalido vindo da URL", async () => {
  const invalidHistory = encodeURIComponent(JSON.stringify([{
    number: "foo",
    status: "final",
    note: "Registro inválido",
    snapshot: archivedRevisionSnapshot,
  }]));
  await browser.goto(`${finalExportsPath}&revisionHistory=${invalidHistory}`);

  assert.doesNotMatch(await browser.evaluate("document.querySelector('.revision-history').innerText"), /NaN|Registro inv.lido/);
  assert.equal(await browser.evaluate(`document.querySelector('[data-view-revision="NaN"]')`), null);
});

test("Centro de Exportacao preserva ao menos um modulo selecionado", async () => {
  await browser.goto(finalExportsPath);
  const modules = ["identification", "production", "inputs", "results", "methodology", "traceability"];
  for (const module of modules.slice(0, -1)) await browser.click(`[data-export-module="${module}"]`);
  await browser.click('[data-export-module="traceability"]');
  assert.equal(await browser.evaluate(`document.querySelectorAll('[data-export-module][aria-pressed="true"]').length`), 1);
  assert.equal(await browser.evaluate(`document.querySelector('[data-export-module="traceability"]').getAttribute('aria-pressed')`), "true");
});

test("rotulo de escopo vindo do Ciclo e exibido como texto seguro", async () => {
  const unsafeCrop = 'Soja<img id="scope-injection">';
  const unsafeCycle = encodeURIComponent(JSON.stringify([{
    number: 1,
    plotCode: "A01",
    crop: unsafeCrop,
    season: "Verão 2026",
    startDate: "2026-01-15",
    endDate: "2026-05-20",
    area: "180",
    production: "612",
    selectedStages: [],
    stageInputs: {},
  }]));
  const path = finalExportsPath
    .replace(`completedCycles=${completedPlotCycles}`, `completedCycles=${unsafeCycle}`)
    .concat(`&exportScope=${encodeURIComponent(`crop:${unsafeCrop}`)}`);
  await browser.goto(path);

  assert.equal(await browser.evaluate("document.querySelector('#scope-injection')"), null);
  assert.match(await browser.evaluate("document.querySelector('.export-center-heading > strong').innerText"), /Soja<img/);
});

test("Centro de Exportacao permanece contido e legivel nos viewports de trabalho", async () => {
  await browser.goto(finalExportsPath);
  for (const [width, height] of [[1440, 1000], [760, 900], [560, 900]]) {
    await browser.resize(width, height);
    const layout = await browser.evaluate("({ innerWidth: window.innerWidth, scrollWidth: document.documentElement.scrollWidth, exportsWidth: document.querySelector('.inventory-exports').getBoundingClientRect().width })");
    assert.equal(layout.scrollWidth <= layout.innerWidth, true, `Exportações transbordaram em ${width}px`);
    assert.equal(layout.exportsWidth <= layout.innerWidth, true, `Centro de Exportação ficou fora do viewport em ${width}px`);
  }
});

test("controles selecionados do Centro de Exportacao mantem contraste minimo", async () => {
  await browser.goto(finalExportsPath);
  assert.equal(await elementContrast('[data-export-format="pdf"]', '[data-export-format="pdf"]') >= 4.5, true);
  assert.equal(await elementContrast('[data-export-module="identification"]', '[data-export-module="identification"]') >= 4.5, true);
  await browser.click('[data-export-format="pdf"]');
  await browser.pressKey("Tab");
  assert.deepEqual(await browser.evaluate("({ outline: getComputedStyle(document.activeElement).outlineStyle, ring: getComputedStyle(document.activeElement).boxShadow })"), {
    outline: "solid",
    ring: "rgb(13, 52, 43) 0px 0px 0px 6px",
  });
});

test("conclusao incompleta retorna ao primeiro campo obrigatorio ausente", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleStep=conclusion`);
  await browser.click('[data-action="complete-cycle"]');

  assert.match(await browser.evaluate("location.search"), /cycleStep=production/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /Informe a produ..o total/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "cycle-production");
});

test("producao do Ciclo rejeita texto nao numerico", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleProduction=abc&cycleStep=production`);
  await browser.click('[data-action="continue-cycle-production"]');

  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /valor num.rico maior que zero/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "cycle-production");
  assert.match(await browser.evaluate("location.search"), /cycleStep=production/);
});

test("producao permite voltar a identificacao", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleStep=production`);
  await browser.click('[data-action="back-to-cycle-identification"]');
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);
});

test("insumos permitem voltar a producao", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleProduction=612&cycleStep=inputs`);
  await browser.click('[data-action="back-to-cycle-production"]');
  assert.match(await browser.evaluate("location.search"), /cycleStep=production/);
});

test("conclusao permite voltar aos insumos", async () => {
  await browser.goto(`${identifiedCyclePath}&cycleProduction=612&cycleStep=conclusion`);
  await browser.click('[data-action="back-to-cycle-inputs"]');
  assert.match(await browser.evaluate("location.search"), /cycleStep=inputs/);
});

test("orientacao de periodo permite revisar o Inventario", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2025-12-15&cycleEnd=2026-05-20&cycleArea=180");
  await browser.click('[data-action="continue-cycle-identification"]');
  await browser.click('[data-action="edit-inventory-period"]');
  assert.match(await browser.evaluate("location.search"), /screen=inventory-preparation/);
  assert.match(await browser.evaluate("location.search"), /step=identity/);
  assert.equal(await browser.evaluate("document.activeElement.id"), "inventory-start");
});

test("Ciclo concluido permite adicionar outro no mesmo Talhao", async () => {
  await browser.goto(completedCyclePath);
  await browser.click('[data-action="add-cycle-same-plot"]');
  assert.match(await browser.evaluate("location.search"), /cycleNumber=2/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /cycleStatus=completed/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /Ciclo 02/i);
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /A01/);
  assert.equal(await browser.evaluate("document.querySelector('#cycle-production')"), null);
});

test("Ciclo concluido com Talhoes abre diretamente o proximo Talhao", async () => {
  await browser.goto(completedCyclePath);

  const completedText = await browser.evaluate("document.querySelector('.cycle-completed').innerText");
  assert.match(completedText, /Adicionar outro ciclo neste Talh.o/);
  assert.match(completedText, /Pr.ximo Talh.o/);
  assert.match(completedText, /Encerrar o cadastro/);
  await browser.click('[data-action="add-cycle-next-plot"]');

  assert.match(await browser.evaluate("location.search"), /cycleNumber=2/);
  assert.match(await browser.evaluate("location.search"), /cyclePlot=B02/);
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /N.o iniciado/);
});

test("proximo Talhao e escolhido entre recortes ainda nao iniciados, com retorno ao inicio da lista", async () => {
  await browser.goto(completedCyclePath.replace("cyclePlot=A01", "cyclePlot=B02"));
  await browser.click('[data-action="add-cycle-next-plot"]');

  assert.match(await browser.evaluate("location.search"), /cyclePlot=A01/);
  assert.match(await browser.evaluate("location.search"), /cycleNumber=2/);
});

test("sobreposicao no mesmo Talhao exige ocupacao e preserva a escolha nos Ciclos envolvidos", async () => {
  await browser.goto(`/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedSoyCycle}&cycleNumber=2&cyclePlot=A01&cycleCrop=Braqui%C3%A1ria&cycleSeason=Cons%C3%B3rcio%202026&cycleStart=2026-02-01&cycleEnd=2026-04-30&cycleArea=180`);

  const overlapContext = await browser.evaluate("document.querySelector('.cycle-overlap-context').innerText");
  assert.match(overlapContext, /intervalos se sobrep.em/i);
  assert.match(overlapContext, /Soja e Braqui.ria na mesma .rea/i);
  assert.match(overlapContext, /Soja e Braqui.ria em .reas separadas/i);

  await browser.click('[data-action="continue-cycle-identification"]');
  assert.match(await browser.evaluate("document.querySelector('.cycle-errors').innerText"), /classifique a ocupa..o/i);
  assert.match(await browser.evaluate("location.search"), /cycleStep=identification/);

  await browser.click('[data-overlap-cycle="1"][data-overlap-occupation="intercropped"]');
  assert.match(await browser.evaluate("location.search"), /cycleOverlaps=/);
  assert.match(await browser.evaluate("document.querySelector('[data-completed-cycle=\"1\"]').innerText"), /Mesma .rea em cons.rcio com o Ciclo 02/i);

  await browser.click('[data-action="continue-cycle-identification"]');
  assert.match(await browser.evaluate("location.search"), /cycleStep=production/);
  await browser.setValue("#cycle-production", "96");
  await browser.click('[data-action="continue-cycle-production"]');
  await browser.click('[data-action="continue-cycle-inputs"]');

  const summary = await browser.evaluate("document.querySelector('.cycle-summary').innerText");
  assert.match(summary, /Mesma .rea em cons.rcio/i);
  assert.match(summary, /Ciclo 01/i);

  await browser.click('[data-action="complete-cycle"]');
  const completed = await browser.evaluate("document.querySelector('.cycle-completed').innerText");
  assert.match(completed, /Mesma .rea em cons.rcio/i);
  assert.match(completed, /Ciclo 01/i);
  assert.match(await browser.evaluate("document.querySelector('[data-completed-cycle=\"1\"]').innerText"), /Mesma .rea em cons.rcio com o Ciclo 02/i);
});

test("Ciclo sem Talhoes concluido permite adicionar outro sem acao territorial", async () => {
  await browser.goto(withoutPlotsCompletedCyclePath);

  const completedText = await browser.evaluate("document.querySelector('.cycle-completed').innerText");
  assert.match(completedText, /progresso da Fazenda/);
  assert.match(completedText, /Adicionar outro ciclo na Fazenda/);
  assert.doesNotMatch(completedText, /Concluir este Talh.o/);
  assert.equal(await browser.evaluate("document.querySelector('[data-action=\"complete-current-plot\"]')"), null);

  await browser.click('[data-action="add-cycle-to-farm"]');
  assert.match(await browser.evaluate("location.search"), /cycleNumber=2/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /cyclePlot|cycleStatus=completed/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /Ciclo 02/i);
  assert.match(await browser.evaluate("document.querySelector('#cycle-step-title').innerText"), /Ciclo produtivo 02/i);
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /Fazenda Horizonte/);
});

test("ciclos sem Talhoes preservam culturas e dados independentes no mesmo periodo", async () => {
  await browser.goto(withoutPlotsCompletedCyclePath);
  await browser.click('[data-action="add-cycle-to-farm"]');

  const firstCycle = await browser.evaluate("document.querySelector('[data-completed-cycle=\"1\"]').innerText");
  assert.match(firstCycle, /Soja/);
  assert.match(firstCycle, /420 ha/);
  assert.match(firstCycle, /1\.428 t/);
  assert.match(firstCycle, /13%/);
  assert.match(firstCycle, /Ureia · 82/);
  assert.equal(await browser.evaluate("document.querySelector('#cycle-crop').value"), "");
  assert.equal(await browser.evaluate("document.querySelector('#cycle-area').value"), "");
  assert.doesNotMatch(await browser.evaluate("location.search"), /cycleArea|cycleProduction|cycleMoisture|cycleInput_/);

  await browser.setValue("#cycle-crop", "Milho");
  await browser.setValue("#cycle-season", "Safrinha 2026");
  await browser.setValue("#cycle-start", "2026-01-15");
  await browser.setValue("#cycle-end", "2026-05-20");
  await browser.setValue("#cycle-area", "160");
  await browser.click('[data-action="continue-cycle-identification"]');
  assert.match(await browser.evaluate("document.querySelector('.cycle-overlap-context').innerText"), /Soja e Milho em .reas separadas/i);
  await browser.click('[data-overlap-cycle="1"][data-overlap-occupation="separate-areas"]');
  await browser.click('[data-action="continue-cycle-identification"]');
  await browser.setValue("#cycle-production", "720");
  await browser.setValue("#cycle-moisture", "14");
  await browser.click('[data-action="continue-cycle-production"]');
  await browser.click('[data-cycle-stage="planting"]');
  await browser.setValue("#cycle-input-planting-name", "Sementes hibridas");
  await browser.setValue("#cycle-input-planting-quantity", "20");
  await browser.click('[data-action="continue-cycle-inputs"]');

  const secondSummary = await browser.evaluate("document.querySelector('.cycle-summary').innerText");
  assert.match(secondSummary, /Fazenda Horizonte/);
  assert.doesNotMatch(secondSummary, /Talh.o/);
  assert.match(secondSummary, /Milho · Safrinha 2026/);
  assert.match(secondSummary, /160 ha/);
  assert.match(secondSummary, /720 t/);
  assert.match(secondSummary, /Sementes hibridas/);
  const relatedFirstCycle = await browser.evaluate("document.querySelector('[data-completed-cycle=\"1\"]').innerText");
  assert.match(relatedFirstCycle, /Soja/);
  assert.match(relatedFirstCycle, /420 ha/);
  assert.match(relatedFirstCycle, /1\.428 t/);
  assert.match(relatedFirstCycle, /Ureia · 82/);
  assert.match(relatedFirstCycle, /.reas separadas com o Ciclo 02/i);

  await browser.click('[data-action="complete-cycle"]');
  await browser.click('[data-action="end-cycle-entry"]');
  const outcome = await browser.evaluate("document.querySelector('.cycle-outcome').innerText");
  assert.match(outcome, /2 Ciclos produtivos conclu.dos/);
  assert.match(outcome, /Soja e Milho/);
  assert.doesNotMatch(outcome, /Talh.o/);
});

test("resumo de ciclos sem Talhoes permanece acessivel nos viewports de trabalho", async () => {
  await browser.goto(withoutPlotsCompletedCyclePath);
  await browser.click('[data-action="add-cycle-to-farm"]');

  for (const [width, height] of [[1440, 1000], [760, 900]]) {
    await browser.resize(width, height);
    const layout = await browser.evaluate(`({ innerWidth: window.innerWidth, scrollWidth: document.documentElement.scrollWidth, cardWidth: document.querySelector('[data-completed-cycle="1"]').getBoundingClientRect().width })`);
    assert.equal(layout.scrollWidth <= layout.innerWidth, true, `resumo de ciclos sem Talhões transbordou em ${width}px`);
    assert.equal(layout.cardWidth <= layout.innerWidth, true, `cartão de ciclo ficou fora do viewport em ${width}px`);
  }
});

test("ultimo Talhao concluido permite encerrar o recorte atual", async () => {
  await browser.goto(completedCyclePath.replace("plots=A01%2CB02", "plots=A01"));
  await browser.click('[data-action="complete-current-plot"]');
  assert.match(await browser.evaluate("location.search"), /cycleOutcome=plot-completed/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-outcome').innerText"), /Talh.o A01 conclu.do/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-outcome').innerText"), /Todos os Talh.es selecionados/);
});

test("Ciclo concluido permite encerrar o cadastro", async () => {
  await browser.goto(completedCyclePath);
  await browser.click('[data-action="end-cycle-entry"]');
  assert.match(await browser.evaluate("location.search"), /cycleOutcome=entry-ended/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-outcome').innerText"), /Cadastro encerrado/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-outcome').innerText"), /trabalho pendente/);
});

test("Novo Inventario nao herda o Ciclo concluido na mesma sessao", async () => {
  await browser.goto("/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20anterior&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180&cycleProduction=612&cycleStep=conclusion&cycleStatus=completed");
  await browser.click('[data-route="farm"]');
  await browser.click('[data-action="new-inventory"]');
  await browser.setValue("#inventory-name", "Inventario novo");
  await browser.setValue("#inventory-start", "2026-01-01");
  await browser.setValue("#inventory-end", "2026-12-31");
  await browser.click('[data-action="continue-inventory-identity"]');
  await browser.click('[data-select-plot="A01"]');
  await browser.click('[data-action="continue-inventory-scope"]');
  await browser.click('[data-action="finish-inventory-preparation"]');

  assert.match(await browser.evaluate("document.querySelector('.inventory-state').innerText"), /N.o iniciado/);
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /Escolha um Talh.o participante/);
  assert.doesNotMatch(await browser.evaluate("location.search"), /cycleStatus|cycleProduction|cyclePlot/);
});

test("cada Fazenda preserva seus proprios Talhoes e documentos simulados", async () => {
  const scenarios = [
    ["cerrado-vivo", "fazenda-horizonte", "A01"],
    ["cerrado-vivo", "fazenda-boa-esperanca", "N01"],
    ["cerrado-vivo", "sitio-santa-luzia", "T01"],
    ["rota-do-algodao", "fazenda-canario", "P01"],
    ["rota-do-algodao", "fazenda-aurora", "L01"],
    ["campos-do-araguaia", "fazenda-ipora", "Q01"],
  ];

  for (const [projectId, farmId, firstPlot] of scenarios) {
    await browser.goto(`/?project=${projectId}&farm=${farmId}&tab=plots`);
    assert.match(await browser.evaluate("document.querySelector('.plot-map').innerText"), new RegExp(firstPlot));
    await browser.click('.farm-nav [data-tab="documents"]');
    assert.match(await browser.evaluate("document.querySelector('.document-list').innerText"), new RegExp(firstPlot));
  }
});

test("controles visiveis respondem a cliques reais de ponteiro", { timeout: 45_000 }, async () => {
  const projectScenarios = [
    ["cerrado-vivo", 3],
    ["rota-do-algodao", 2],
    ["campos-do-araguaia", 1],
  ];

  for (let index = 0; index < projectScenarios.length; index += 1) {
    await browser.goto();
    await browser.click("[data-project-id]", index);
    assert.match(await browser.evaluate("location.search"), new RegExp(projectScenarios[index][0]));
  }

  for (const [projectId, farmCount] of projectScenarios) {
    for (let index = 0; index < farmCount; index += 1) {
      await browser.goto(`/?project=${projectId}`);
      await browser.click("[data-farm-id]", index);
      assert.match(await browser.evaluate("location.search"), /farm=/);
    }
  }

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte');
  await browser.click('[data-action="toggle-search"]');
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.search-drawer'))"), true);
  await browser.click(".search-close-button");
  assert.equal(await browser.evaluate("Boolean(document.querySelector('.search-drawer'))"), false);
  await browser.click('[data-action="toggle-search"]');
  await browser.type("#global-search", "Iporá");
  await browser.click("[data-search-farm]");
  assert.match(await browser.evaluate("location.search"), /fazenda-ipora/);

  await browser.click('[data-action="toggle-profile"]');
  assert.match(await browser.evaluate("document.querySelector('.profile-popover').innerText"), /Sessão simulada/);
  await browser.click('[data-route="projects"]');
  assert.equal(await browser.evaluate("location.search"), "");

  await browser.goto();
  await browser.click('[data-action="toggle-search"]');
  await browser.type("#global-search", "Cerrado Vivo");
  await browser.click('[data-search-project]:not([data-search-farm])');
  assert.match(await browser.evaluate("location.search"), /project=cerrado-vivo/);
  assert.equal(await browser.evaluate("new URLSearchParams(location.search).has('farm')"), false);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte');
  await browser.click("[data-breadcrumb-project]");
  assert.equal(await browser.evaluate("new URLSearchParams(location.search).has('farm')"), false);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte');
  for (const [tab, heading] of [
    ["inventories", "Avaliações independentes no tempo"],
    ["plots", "O território permanente da Fazenda"],
    ["documents", "Referências ligadas à Fazenda"],
    ["overview", "Bom trabalho começa pelo contexto certo"],
  ]) {
    await browser.click(`.farm-nav [data-tab="${tab}"]`);
    assert.match(await browser.evaluate("document.querySelector('#farm-page-title').innerText"), new RegExp(heading));
  }

  await browser.click('.farm-summary-strip [data-tab="plots"]');
  assert.match(await browser.evaluate("location.search"), /tab=plots/);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte');
  await browser.click('.farm-summary-strip [data-tab="inventories"]');
  assert.match(await browser.evaluate("location.search"), /tab=inventories/);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte');
  await browser.click('.resume-footer [data-action="future-inventory"]');
  assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /próximo ticket/);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte&tab=inventories');
  const inventoryActionCount = await browser.evaluate("document.querySelectorAll('.inventory-list [data-action=\"future-inventory\"]').length");
  for (let index = 0; index < inventoryActionCount; index += 1) {
    await browser.click('.inventory-list [data-action="future-inventory"]', index);
    assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /próximo ticket/);
  }
  await browser.click('.farm-page-heading [data-action="new-inventory"]');
  assert.match(await browser.evaluate("location.search"), /screen=inventory-preparation/);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte&tab=plots');
  for (let index = 0; index < 4; index += 1) {
    await browser.click(".plot-list [data-plot]", index);
    assert.match(await browser.evaluate("document.querySelector('.plot-detail').innerText"), /Talhão selecionado/);
  }
  await browser.click('[data-action="future-plot"]');
  assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /Cadastro simulado/);

  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte&tab=documents');
  for (let index = 0; index < 3; index += 1) {
    await browser.click('.document-list [data-action="open-document"]', index);
    assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /Pré-visualização simulada/);
  }
  await browser.click('[data-action="future-document"]');
  assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /adicionado à fila local/);
});

test("percurso completo com Talhoes vai de Projeto a Exportacao e abre nova Revisao", { timeout: 30_000 }, async () => {
  await prepareInventoryFromProjects({ name: "Inventário com Talhões 2026", mode: "with-plots" });
  assert.match(await browser.evaluate("location.search"), /screen=first-cycle/);
  assert.match(await browser.evaluate("location.search"), /plots=A01/);

  await completeCycleThroughControls({
    mode: "with-plots",
    crop: "Soja",
    season: "Verão 2026",
    area: "180",
    production: "612",
  });
  await browser.click('[data-inventory-section="results"]');
  assert.equal(await browser.evaluate("document.querySelector('.inventory-results').dataset.resultState"), "final");
  assert.match(await browser.evaluate("document.querySelector('.inventory-results').innerText"), /Resultado consolidado/);
  assert.match(await browser.evaluate("document.querySelector('.inventory-results').innerText"), /Leitura por Talh.o/);
  await browser.click('[data-action="preview-final-report"]');
  assert.match(await browser.evaluate("document.querySelector('.result-preview').innerText"), /relat.rio consolidado/i);
  await browser.click('[data-action="close-result-preview"]');

  await browser.click('[data-inventory-section="exports"]');
  await browser.setValue("#revision-note", "Finalização inicial demonstrativa");
  await browser.click('[data-action="finalize-revision"]');
  assert.match(await browser.evaluate("document.querySelector('.revision-status').innerText"), /Revis.o vigente 01[\s\S]*Somente leitura/);
  await browser.click('[data-export-format="pdf"]');
  await browser.click('[data-action="confirm-export-simulation"]');
  await browser.click('[data-action="generate-simulated-export"]');
  assert.match(await browser.evaluate("document.querySelector('.export-result').innerText"), /Exporta..o simulada confirmada[\s\S]*PDF/);

  await browser.click('[data-action="create-correction"]');
  const revisionText = await browser.evaluate("document.querySelector('.revision-status').innerText");
  assert.match(revisionText, /Revis.o 02[\s\S]*Rascunho/);
  assert.match(revisionText, /Revis.o vigente 01 permanece publicada/);
  assert.equal(await browser.evaluate("Boolean(document.querySelector('[data-view-revision=\"1\"]'))"), true);
});

test("percurso completo sem Talhoes chega a Exportacao sem residuos territoriais", { timeout: 30_000 }, async () => {
  await prepareInventoryFromProjects({ name: "Inventário sem Talhões 2026", mode: "without-plots" });
  assert.match(await browser.evaluate("document.querySelector('.cycle-territory').innerText"), /sem Talh.es/i);
  assert.equal(await browser.evaluate("document.querySelector('[data-cycle-plot]')"), null);

  await completeCycleThroughControls({
    mode: "without-plots",
    crop: "Soja",
    season: "Verão 2026",
    area: "420",
    production: "1428",
  });
  await browser.click('[data-inventory-section="results"]');
  const results = await browser.evaluate("document.querySelector('.inventory-results').innerText");
  assert.match(results, /Resultado consolidado/);
  assert.match(results, /Sem camada territorial/);
  assert.doesNotMatch(results, /Leitura por Talh.o/);
  assert.equal(await browser.evaluate("document.querySelector('[data-result-plot]')"), null);

  await browser.click('[data-inventory-section="exports"]');
  const scopes = await browser.evaluate("[...document.querySelectorAll('#export-scope option')].map((option) => option.value)");
  assert.equal(scopes.some((scope) => scope.startsWith("plot:")), false);
  assert.doesNotMatch(await browser.evaluate("document.querySelector('.export-center').innerText"), /Talh.o/);
  await browser.setValue("#revision-note", "Finalização inicial sem recorte territorial");
  await browser.click('[data-action="finalize-revision"]');
  await browser.click('[data-export-format="icv"]');
  await browser.click('[data-action="confirm-export-simulation"]');
  await browser.click('[data-action="generate-simulated-export"]');
  const exportResult = await browser.evaluate("document.querySelector('.export-result').innerText");
  assert.match(exportResult, /Exporta..o simulada confirmada/);
  assert.match(exportResult, /ICV/);
  assert.doesNotMatch(exportResult, /Talh.o/);
});

test("conteudo e controles permanecem visiveis com movimento reduzido", async () => {
  await browser.emulateReducedMotion(true);
  const paths = [
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=identity",
    `${identifiedCyclePath}&cycleProduction=612&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleQuantity_fertilization=82&cycleStep=inputs`,
    partialResultsPath,
    finalExportsPath,
  ];

  for (const pathname of paths) {
    await browser.goto(pathname);
    const visibility = await browser.evaluate(`(() => {
      const candidates = [...document.querySelectorAll('main h1, main h2, main h3, main p, main button, main input, main select, main textarea')];
      const hidden = candidates.filter((element) => {
        const style = getComputedStyle(element);
        const rect = element.getBoundingClientRect();
        return style.display === 'none' || style.visibility !== 'visible' || Number(style.opacity) === 0 || rect.width === 0 || rect.height === 0;
      }).map((element) => element.textContent?.trim() || element.id);
      const moving = [...document.querySelectorAll('.direction-mark')].map((element) => parseFloat(getComputedStyle(element).transitionDuration) || 0);
      return { reduced: matchMedia('(prefers-reduced-motion: reduce)').matches, hidden, moving };
    })()`);
    assert.equal(visibility.reduced, true);
    assert.deepEqual(visibility.hidden, []);
    assert.equal(visibility.moving.every((duration) => duration <= 0.001), true);
  }
});

test("textos e controles respeitam limites de recorte nos viewports de trabalho", async () => {
  const paths = [
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=identity",
    `${identifiedCyclePath}&cycleProduction=612&cycleStages=fertilization&cycleInput_fertilization=Ureia&cycleQuantity_fertilization=82&cycleStep=inputs`,
    partialResultsPath,
    finalExportsPath,
    `${withoutPlotsCompletedCyclePath}&cycleOutcome=entry-ended&inventorySection=exports`,
  ];

  for (const [width, height] of [[1440, 1000], [760, 900]]) {
    await browser.resize(width, height);
    for (const pathname of paths) {
      await browser.goto(pathname);
      const layout = await browser.evaluate(`(() => {
        const visible = (element) => {
          const style = getComputedStyle(element);
          const rect = element.getBoundingClientRect();
          return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0;
        };
        const controlsOutside = [...document.querySelectorAll('button,input,select,textarea,a[href]')]
          .filter(visible)
          .filter((element) => {
            const rect = element.getBoundingClientRect();
            return rect.left < -1 || rect.right > innerWidth + 1;
          })
          .map((element) => element.textContent?.trim() || element.id);
        const clippedText = [...document.querySelectorAll('h1,h2,h3,p,button,label,summary,strong,small')]
          .filter(visible)
          .flatMap((element) => {
            const rect = element.getBoundingClientRect();
            let ancestor = element.parentElement;
            while (ancestor) {
              const style = getComputedStyle(ancestor);
              if (/(hidden|clip|auto|scroll)/.test(style.overflow + style.overflowX + style.overflowY)) {
                const boundary = ancestor.getBoundingClientRect();
                if (rect.left < boundary.left - 1 || rect.right > boundary.right + 1 || rect.top < boundary.top - 1 || rect.bottom > boundary.bottom + 1) {
                  return [element.textContent?.trim().slice(0, 80) || element.tagName];
                }
              }
              ancestor = ancestor.parentElement;
            }
            return [];
          });
        return { innerWidth, scrollWidth: document.documentElement.scrollWidth, controlsOutside, clippedText };
      })()`);
      assert.equal(layout.scrollWidth <= layout.innerWidth, true, `overflow horizontal em ${width}px para ${pathname}`);
      assert.deepEqual(layout.controlsOutside, [], `controles fora do viewport em ${width}px para ${pathname}`);
      assert.deepEqual(layout.clippedText, [], `texto cortado em ${width}px para ${pathname}`);
    }
  }
});

test("shell permanece dentro do viewport amplo e reduzido", async () => {
  await browser.goto('/?project=cerrado-vivo&farm=fazenda-horizonte');
  for (const [width, height] of [[1440, 1000], [760, 900]]) {
    await browser.resize(width, height);
    const layout = await browser.evaluate(`(() => {
      const visibleButtons = [...document.querySelectorAll('button')].filter((button) => {
        const rect = button.getBoundingClientRect();
        return rect.width > 0 && rect.height > 0;
      });
      const collisions = [];
      for (let first = 0; first < visibleButtons.length; first += 1) {
        for (let second = first + 1; second < visibleButtons.length; second += 1) {
          const a = visibleButtons[first].getBoundingClientRect();
          const b = visibleButtons[second].getBoundingClientRect();
          if (a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top) {
            collisions.push([visibleButtons[first].innerText, visibleButtons[second].innerText]);
          }
        }
      }
      return {
        innerWidth: window.innerWidth,
        scrollWidth: document.documentElement.scrollWidth,
        controlsOutside: visibleButtons.filter((button) => {
          const rect = button.getBoundingClientRect();
          return rect.left < -1 || rect.right > window.innerWidth + 1;
        }).map((button) => button.innerText),
        collisions,
      };
    })()`);
    assert.equal(layout.scrollWidth <= layout.innerWidth, true, `overflow horizontal em ${width}px`);
    assert.deepEqual(layout.controlsOutside, [], `controles fora do viewport em ${width}px`);
    assert.deepEqual(layout.collisions, [], `controles sobrepostos em ${width}px`);
  }
});

test("preparacao e primeiro Ciclo permanecem acessiveis em viewport amplo e reduzido", async () => {
  const paths = [
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=identity",
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=scope&mode=with-plots",
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=context&mode=without-plots",
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=inventory-preparation&step=context&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&adjust=1",
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&mode=without-plots&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all",
    `/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&completedCycles=${completedSoyCycle}&cycleNumber=2&cyclePlot=A01&cycleCrop=Braqui%C3%A1ria&cycleSeason=Cons%C3%B3rcio%202026&cycleStart=2026-02-01&cycleEnd=2026-04-30&cycleArea=180`,
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180&cycleStep=production",
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180&cycleProduction=612&cycleStages=planting%2Cfertilization&cycleInput_fertilization=Ureia&cycleQuantity_fertilization=82&cycleStep=inputs",
    "/?project=cerrado-vivo&farm=fazenda-horizonte&screen=first-cycle&inventory=Inventario%20demonstrativo&start=2026-01-01&end=2026-12-31&scope=all&mode=with-plots&plots=A01%2CB02&cyclePlot=A01&cycleCrop=Soja&cycleSeason=Verao%202026&cycleStart=2026-01-15&cycleEnd=2026-05-20&cycleArea=180&cycleProduction=612&cycleStep=conclusion&cycleStatus=completed",
  ];

  for (const pathname of paths) {
    await browser.goto(pathname);
    for (const [width, height] of [[1440, 1000], [760, 900]]) {
      await browser.resize(width, height);
      const layout = await browser.evaluate(`(() => {
        const visibleControls = [...document.querySelectorAll('button, input, select')].filter((control) => {
          const rect = control.getBoundingClientRect();
          return rect.width > 0 && rect.height > 0;
        });
        return {
          innerWidth: window.innerWidth,
          scrollWidth: document.documentElement.scrollWidth,
          breadcrumbOverflows: document.querySelector('.breadcrumbs').scrollWidth > document.querySelector('.breadcrumbs').clientWidth,
          controlsOutside: visibleControls.filter((control) => {
            const rect = control.getBoundingClientRect();
            return rect.left < -1 || rect.right > window.innerWidth + 1;
          }).map((control) => control.id || control.innerText),
        };
      })()`);
      assert.equal(layout.scrollWidth <= layout.innerWidth, true, `overflow horizontal em ${width}px para ${pathname}`);
      assert.equal(layout.breadcrumbOverflows, false, `breadcrumb truncado em ${width}px para ${pathname}`);
      assert.deepEqual(layout.controlsOutside, [], `controles fora do viewport em ${width}px para ${pathname}`);
    }
  }
});

test("execucao carrega somente recursos do servidor local", async () => {
  await browser.goto();
  const resourceOrigins = await browser.evaluate("performance.getEntriesByType('resource').map((entry) => new URL(entry.name).origin)");
  assert.deepEqual([...new Set(resourceOrigins)], [BASE_URL]);
});
