import { defineConfig } from "vitest/config";
import vite from "./vite.config";

export default defineConfig({
  plugins: vite.plugins,
  test: {
    environment: "node",
    include: ["src/**/*.test.ts"],
  },
});
