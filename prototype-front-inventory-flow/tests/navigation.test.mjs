import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { mkdtemp } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import { after, before, test } from "node:test";

const HOST = "127.0.0.1";
const PORT = 4183;
const BASE_URL = `http://${HOST}:${PORT}`;
const CHROME_PATH = process.env.CHROME_PATH ?? "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const delay = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));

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

  return {
    click,
    evaluate,
    goto,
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

after(() => {
  browser?.close();
  server?.kill();
});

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
  await browser.click('.farm-page-heading [data-action="future-inventory"]');
  assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /próximo ticket/);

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

test("execucao carrega somente recursos do servidor local", async () => {
  await browser.goto();
  const resourceOrigins = await browser.evaluate("performance.getEntriesByType('resource').map((entry) => new URL(entry.name).origin)");
  assert.deepEqual([...new Set(resourceOrigins)], [BASE_URL]);
});
