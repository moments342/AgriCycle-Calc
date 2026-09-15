import { existsSync, readdirSync } from "node:fs";
import { homedir } from "node:os";
import { resolve, join } from "node:path";
import { fileURLToPath } from "node:url";
import { spawn } from "node:child_process";

function cachedMaven(directory, depth = 0) {
  if (!existsSync(directory) || depth > 4) return undefined;
  const executable = join(directory, "bin", process.platform === "win32" ? "mvn.cmd" : "mvn");
  if (existsSync(executable)) return executable;
  for (const child of readdirSync(directory, { withFileTypes: true })) {
    if (!child.isDirectory()) continue;
    const found = cachedMaven(join(directory, child.name), depth + 1);
    if (found) return found;
  }
}

const maven = process.env.AGRICYCLE_MAVEN || cachedMaven(join(homedir(), ".m2", "wrapper", "dists")) || "mvn";
const windows = process.platform === "win32";
const child = spawn(windows ? `"${maven}"` : maven,
  ["-q", "-Dspring-boot.run.useTestClasspath=true", "spring-boot:run"], {
    cwd: resolve(fileURLToPath(new URL("../../Backend/", import.meta.url))),
    shell: windows,
    stdio: "inherit",
    env: {
      ...process.env,
      SERVER_PORT: "18081",
      SPRING_DATASOURCE_URL: "jdbc:h2:mem:agricycle_e2e;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
      SPRING_DATASOURCE_USERNAME: "sa",
      SPRING_DATASOURCE_PASSWORD: "",
      APP_SEGURANCA_CORS_ORIGENS: "http://127.0.0.1:15173",
      APP_SEED_ADMIN_EMAIL: "admin@agricycle.local",
      APP_SEED_ADMIN_SENHA: "AdminP03!",
    },
  });
child.on("error", error => { console.error(error); process.exitCode = 1; });
child.on("exit", code => { process.exitCode = code ?? 1; });
