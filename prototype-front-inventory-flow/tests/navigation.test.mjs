import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { mkdtemp } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import test from "node:test";

const HOST = "127.0.0.1";
const PORT = 4182;
const BASE_URL = `http://${HOST}:${PORT}`;
const CHROME_PATH = process.env.CHROME_PATH ?? "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";

const delay = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));

async function waitForHttp(url, attempts = 40) {
  for (let attempt = 0; attempt < attempts; attempt += 1) {
    try {
      const response = await fetch(url);
      if (response.ok) return;
    } catch {
      // O servidor ainda esta iniciando.
    }
    await delay(100);
  }
  throw new Error(`Servidor nao respondeu em ${url}`);
}

async function openBrowser(url) {
  const profile = await mkdtemp(path.join(tmpdir(), "agricycle-inventory-prototype-"));
  const debuggingPort = 9332;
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
    `http://${HOST}:${debuggingPort}/json/new?${encodeURIComponent(url)}`,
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
  await command("Page.navigate", { url });
  await delay(250);

  async function evaluate(expression) {
    const result = await command("Runtime.evaluate", {
      expression,
      awaitPromise: true,
      returnByValue: true,
    });
    if (result.exceptionDetails) throw new Error(result.exceptionDetails.text);
    return result.result.value;
  }

  return {
    evaluate,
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

test("Assistente tecnico navega de Projetos ate o ambiente isolado da Fazenda", async (t) => {
  const server = spawn(process.execPath, ["server.mjs"], {
    cwd: path.resolve(import.meta.dirname, ".."),
    env: { ...process.env, HOST, PORT: String(PORT) },
    stdio: "ignore",
  });
  t.after(() => server.kill());

  await waitForHttp(BASE_URL);
  const browser = await openBrowser(BASE_URL);
  t.after(() => browser.close());

  assert.match(await browser.evaluate("document.body.innerText"), /Projetos/);

  await browser.evaluate("document.querySelector('[data-project-id=\"cerrado-vivo\"]').click()");
  await delay(100);
  assert.match(await browser.evaluate("document.body.innerText"), /Fazendas do projeto/);
  assert.match(await browser.evaluate("document.body.innerText"), /Fazenda Horizonte/);

  await browser.evaluate("document.querySelector('[data-farm-id=\"fazenda-horizonte\"]').click()");
  await delay(100);
  const farmText = await browser.evaluate("document.body.innerText");
  assert.match(farmText, /Visao geral|Visão geral/);
  assert.match(farmText, /Inventarios|Inventários/);
  assert.match(farmText, /Talhoes|Talhões/);
  assert.match(farmText, /Cerrado Vivo/);
  assert.match(farmText, /Fazenda Horizonte/);

  for (const [tab, expectedText] of [
    ["inventories", "Avaliações independentes no tempo"],
    ["plots", "O território permanente da Fazenda"],
    ["documents", "Referências ligadas à Fazenda"],
    ["overview", "Bom trabalho começa pelo contexto certo"],
  ]) {
    await browser.evaluate(`document.querySelector('[data-tab="${tab}"]').click()`);
    await delay(60);
    assert.match(await browser.evaluate("document.body.innerText"), new RegExp(expectedText));
  }

  await browser.evaluate("document.querySelector('[data-action=\"future-inventory\"]').click()");
  assert.match(await browser.evaluate("document.querySelector('#toast-region').innerText"), /próximo ticket/);

  for (const [width, height] of [[1440, 1000], [760, 900]]) {
    await browser.resize(width, height);
    const layout = await browser.evaluate(`(() => {
      const visibleButtons = [...document.querySelectorAll('button')].filter((button) => {
        const rect = button.getBoundingClientRect();
        return rect.width > 0 && rect.height > 0;
      });
      return {
        innerWidth: window.innerWidth,
        scrollWidth: document.documentElement.scrollWidth,
        buttonsOutsideViewport: visibleButtons.filter((button) => {
          const rect = button.getBoundingClientRect();
          return rect.left < -1 || rect.right > window.innerWidth + 1;
        }).map((button) => button.textContent.trim()),
      };
    })()`);
    assert.equal(layout.scrollWidth <= layout.innerWidth, true, `overflow horizontal em ${width}px`);
    assert.deepEqual(layout.buttonsOutsideViewport, [], `controles fora do viewport em ${width}px`);
  }
});
