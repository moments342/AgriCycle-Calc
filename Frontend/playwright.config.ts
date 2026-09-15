import { defineConfig } from "@playwright/test";

export default defineConfig({
  testDir: "./tests",
  timeout: 60_000,
  expect: { timeout: 10_000 },
  workers: 1,
  outputDir: "test-results",
  use: { baseURL: "http://127.0.0.1:15173", channel: "chrome", trace: "retain-on-failure" },
  projects: [
    { name: "desktop", use: { viewport: { width: 1440, height: 1000 } } },
    { name: "tablet", use: { viewport: { width: 768, height: 1024 } } },
    { name: "celular", use: { viewport: { width: 390, height: 844 } } },
  ],
  webServer: [
    { command: "node scripts/start-e2e-backend.mjs", url: "http://127.0.0.1:18081/actuator/health", timeout: 120_000 },
    { command: "npm run dev -- --host 127.0.0.1 --port 15173 --strictPort", url: "http://127.0.0.1:15173",
      env: { VITE_API_URL: "http://127.0.0.1:18081" } },
  ],
});
