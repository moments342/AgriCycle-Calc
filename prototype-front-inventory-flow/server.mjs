import { createServer } from "node:http";
import { readFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.dirname(fileURLToPath(import.meta.url));
const host = process.env.HOST ?? "127.0.0.1";
const port = Number(process.env.PORT ?? 4182);
const contentTypes = {
  ".css": "text/css; charset=utf-8",
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".svg": "image/svg+xml",
};

createServer(async (request, response) => {
  const pathname = new URL(request.url, `http://${request.headers.host}`).pathname;
  const requestedFile = pathname === "/"
    ? path.join(root, "index.html")
    : pathname === "/assets/agricycle-logo.svg"
      ? path.join(root, "..", "agricycle-logo.svg")
      : path.join(root, pathname.replace(/^\/+/, ""));
  const resolvedFile = path.resolve(requestedFile);
  const allowedRoots = [path.resolve(root), path.resolve(root, "..", "agricycle-logo.svg")];
  const isAllowed = resolvedFile.startsWith(`${allowedRoots[0]}${path.sep}`)
    || allowedRoots.includes(resolvedFile);

  if (!isAllowed) {
    response.writeHead(403).end("Forbidden");
    return;
  }

  try {
    const body = await readFile(resolvedFile);
    response.writeHead(200, {
      "Content-Type": contentTypes[path.extname(resolvedFile)] ?? "application/octet-stream",
      "Cache-Control": "no-store",
    });
    response.end(body);
  } catch {
    response.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
    response.end("Not found");
  }
}).listen(port, host, () => {
  console.log(`Agricycle prototype: http://${host}:${port}`);
});
