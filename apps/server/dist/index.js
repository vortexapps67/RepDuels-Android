"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const http_1 = __importDefault(require("http"));
const socket_io_1 = require("socket.io");
const app_1 = require("./app");
const env_1 = require("./config/env");
const duel_engine_1 = require("./socket/duel-engine");
const app = (0, app_1.createApp)();
const httpServer = http_1.default.createServer(app);
const io = new socket_io_1.Server(httpServer, {
    cors: {
        origin: env_1.env.CORS_ORIGIN.split(",").map((s) => s.trim()),
        credentials: true,
    },
});
new duel_engine_1.DuelEngine(io);
httpServer.listen(env_1.env.PORT, () => {
    console.log(`[REPDUEL Server] Listening on http://localhost:${env_1.env.PORT}`);
});
