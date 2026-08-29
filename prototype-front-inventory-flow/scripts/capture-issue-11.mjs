import { spawn } from "node:child_process";
import { mkdir, mkdtemp, rm, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const evidenceDirectory = path.join(root, "evidence", "issue-11");
const chromePath = process.env.CHROME_PATH ?? "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const host = "127.0.0.1";
const port = 4186;
const debuggingPort = 9346;
const baseUrl = `http://${host}:${port}`;

const completedWithPlots = [{
  number: 1,
  plotCode: "A01",
  crop: "Soja",
  season: "Verão 2026",
  startDate: "2026-01-15",
  endDate: "2026-05-20",
  area: "180",
  production: "612",
  moisture: "13",
  selectedStages: ["fertilization"],
  stageInputs: { fertilization: [{ name: "Ureia", quantity: "82" }] },
}];
const completedWithoutPlots = completedWithPlots.map((cycle) => ({
  ...cycle,
  plotCode: "",
  area: "420",
  production: "1428",
}));

function scenarioUrl(entries) {
  return `${baseUrl}/?${new URLSearchParams(entries)}`;
}

const inventoryEntries = {
  project: "cerrado-vivo",
  farm: "fazenda-horizonte",
  inventory: "Inventário demonstrativo 2026",
  start: "2026-01-01",
  end: "2026-12-31",
  scope: "all",
};
const withPlotsEntries = { ...inventoryEntries, mode: "with-plots", plots: "A01,B02" };
const withoutPlotsEntries = { ...inventoryEntries, mode: "without-plots" };
const cycleEntries = {
  screen: "first-cycle",
  cycleCrop: "Soja",
  cycleSeason: "Verão 2026",
  cycleStart: "2026-01-15",
  cycleEnd: "2026-05-20",
};
const inputEntries = {
  cycleProduction: "612",
  cycleStages: "fertilization",
  cycleInput_fertilization: "Ureia",
  cycleQuantity_fertilization: "82",
  cycleStep: "inputs",
};

const scenarios = [
  ["com-talhoes-01-preparacao.png", scenarioUrl({ ...withPlotsEntries, screen: "inventory-preparation", step: "context", adjust: "1" })],
  ["com-talhoes-02-ciclo.png", scenarioUrl({ ...withPlotsEntries, ...cycleEntries, cyclePlot: "A01", cycleArea: "180", cycleStep: "production" })],
  ["com-talhoes-03-insumos.png", scenarioUrl({ ...withPlotsEntries, ...cycleEntries, cyclePlot: "A01", cycleArea: "180", ...inputEntries })],
  ["com-talhoes-04-previa-parcial.png", scenarioUrl({ ...withPlotsEntries, ...cycleEntries, cycleNumber: "2", cyclePlot: "A01", cycleCrop: "Milho", cycleSeason: "Safrinha 2026", cycleStart: "2026-06-01", cycleEnd: "2026-09-30", cycleArea: "180", cycleProduction: "540", cycleStep: "inputs", completedCycles: JSON.stringify(completedWithPlots), inventorySection: "results" })],
  ["com-talhoes-05-consolidado.png", scenarioUrl({ ...withPlotsEntries, ...cycleEntries, cycleNumber: "2", cyclePlot: "B02", cycleCrop: "Milho", cycleSeason: "Safrinha 2026", cycleStart: "2026-06-01", cycleEnd: "2026-09-30", cycleArea: "164", cycleProduction: "540", cycleStep: "conclusion", cycleStatus: "completed", completedCycles: JSON.stringify(completedWithPlots), inventorySection: "results" })],
  ["com-talhoes-06-exportacao.png", scenarioUrl({ ...withPlotsEntries, ...cycleEntries, cycleNumber: "2", cyclePlot: "B02", cycleCrop: "Milho", cycleSeason: "Safrinha 2026", cycleStart: "2026-06-01", cycleEnd: "2026-09-30", cycleArea: "164", cycleProduction: "540", cycleStep: "conclusion", cycleStatus: "completed", cycleOutcome: "entry-ended", completedCycles: JSON.stringify(completedWithPlots), revisionStatus: "final", currentRevision: "1", inventorySection: "exports" })],
  ["sem-talhoes-01-preparacao.png", scenarioUrl({ ...withoutPlotsEntries, screen: "inventory-preparation", step: "context", adjust: "1" })],
  ["sem-talhoes-02-ciclo.png", scenarioUrl({ ...withoutPlotsEntries, ...cycleEntries, cycleArea: "420", cycleStep: "production" })],
  ["sem-talhoes-03-insumos.png", scenarioUrl({ ...withoutPlotsEntries, ...cycleEntries, cycleArea: "420", ...inputEntries, cycleProduction: "1428" })],
  ["sem-talhoes-04-previa-parcial.png", scenarioUrl({ ...withoutPlotsEntries, ...cycleEntries, cycleNumber: "2", cycleCrop: "Milho", cycleSeason: "Safrinha 2026", cycleStart: "2026-06-01", cycleEnd: "2026-09-30", cycleArea: "360", cycleProduction: "1080", cycleStep: "inputs", completedCycles: JSON.stringify(completedWithoutPlots), inventorySection: "results" })],
  ["sem-talhoes-05-consolidado.png", scenarioUrl({ ...withoutPlotsEntries, ...cycleEntries, cycleArea: "420", cycleProduction: "1428", cycleStep: "conclusion", cycleStatus: "completed", cycleOutcome: "entry-ended", inventorySection: "results" })],
  ["sem-talhoes-06-exportacao.png", scenarioUrl({ ...withoutPlotsEntries, ...cycleEntries, cycleArea: "420", cycleProduction: "1428", cycleStep: "conclusion", cycleStatus: "completed", cycleOutcome: "entry-ended", revisionStatus: "final", currentRevision: "1", inventorySection: "exports" })],
];

async function waitForHttp(url, attempts = 50) {
  for (let attempt = 0; attempt < attempts; attempt += 1) {
    try {
      const response = await fetch(url);
      if (response.ok) return;
    } catch {
      // O servidor local ainda está iniciando.
    }
    await new Promise((resolve) => setTimeout(resolve, 100));
  }
  throw new Error(`Servidor não respondeu em ${url}`);
}

async function openBrowser(profile) {
  const chrome = spawn(chromePath, [
    "--headless=new",
    "--disable-gpu",
    "--disable-background-networking",
    "--disable-component-update",
    "--no-first-run",
    `--user-data-dir=${profile}`,
    `--remote-debugging-port=${debuggingPort}`,
    "about:blank",
  ], { cwd: root, stdio: "ignore" });
  await waitForHttp(`http://${host}:${debuggingPort}/json/version`);
  const target = await fetch(
    `http://${host}:${debuggingPort}/json/new?${encodeURIComponent(baseUrl)}`,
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
  await command("Emulation.setDeviceMetricsOverride", {
    width: 1440,
    height: 1000,
    deviceScaleFactor: 1,
    mobile: false,
  });

  return { chrome, command, socket };
}

async function waitForRenderedPage(command) {
  for (let attempt = 0; attempt < 50; attempt += 1) {
    const result = await command("Runtime.evaluate", {
      expression: "document.readyState === 'complete' && Boolean(document.querySelector('main'))",
      returnByValue: true,
    });
    if (result.result.value === true) return;
    await new Promise((resolve) => setTimeout(resolve, 100));
  }
  throw new Error("A tela não terminou de renderizar antes da captura");
}

await mkdir(evidenceDirectory, { recursive: true });
const server = spawn(process.execPath, ["server.mjs"], {
  cwd: root,
  env: { ...process.env, HOST: host, PORT: String(port) },
  stdio: "ignore",
});

try {
  await waitForHttp(baseUrl);
  const profile = await mkdtemp(path.join(tmpdir(), "agricycle-issue-11-capture-"));
  const controlledBrowser = await openBrowser(profile);
  try {
    for (const [filename, url] of scenarios) {
      const output = path.join(evidenceDirectory, filename);
      await controlledBrowser.command("Page.navigate", { url });
      await waitForRenderedPage(controlledBrowser.command);
      await new Promise((resolve) => setTimeout(resolve, 200));
      const { contentSize } = await controlledBrowser.command("Page.getLayoutMetrics");
      const screenshot = await controlledBrowser.command("Page.captureScreenshot", {
        format: "png",
        fromSurface: true,
        captureBeyondViewport: true,
        clip: {
          x: 0,
          y: 0,
          width: Math.ceil(contentSize.width),
          height: Math.ceil(contentSize.height),
          scale: 1,
        },
      });
      await writeFile(output, Buffer.from(screenshot.data, "base64"));
      console.log(`Captura criada: ${path.relative(root, output)}`);
    }
  } finally {
    const browserExited = new Promise((resolve) => {
      controlledBrowser.chrome.once("exit", resolve);
    });
    await controlledBrowser.command("Browser.close").catch(() => undefined);
    await Promise.race([
      browserExited,
      new Promise((resolve) => setTimeout(resolve, 2_000)),
    ]);
    controlledBrowser.socket.close();
    if (controlledBrowser.chrome.exitCode === null) controlledBrowser.chrome.kill();
    await rm(profile, {
      recursive: true,
      force: true,
      maxRetries: 20,
      retryDelay: 100,
    });
  }
} finally {
  server.kill();
}
