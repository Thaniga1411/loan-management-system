import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  // The browser only talks to one origin, so no CORS setup is needed.
  server: { port: 5173, proxy: { "/api": "http://localhost:8080" } },
});
