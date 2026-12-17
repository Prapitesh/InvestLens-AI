import { defineConfig } from "vite";
export default defineConfig({
  server: {
    host: "127.0.0.1",
    port: 5173,
    strictPort: true,
    proxy: {
      "/api": process.env.INVESTLENS_API_TARGET || "http://127.0.0.1:8080",
    },
  },
  preview: {
    host: "127.0.0.1",
    port: 4173,
    proxy: {
      "/api": process.env.INVESTLENS_API_TARGET || "http://127.0.0.1:8080",
    },
  },
});
