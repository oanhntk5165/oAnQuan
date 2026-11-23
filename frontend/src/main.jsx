/**
 * Điểm khởi chạy giao diện: tìm phần tử gốc trong HTML, tạo ứng dụng React và gắn
 * các kiểu dùng chung trước khi hiển thị màn hình đầu tiên.
 */
import React from "react";
import { createRoot } from "react-dom/client";
import App from "./app/App.jsx";
import "./styles/theme.css";
import "./styles/lobby.css";
import "./styles/game.css";
import "./styles/pages.css";
import "./styles/responsive.css";
import "./styles/home.css";
import "./styles/community-chat.css";
import "./styles/auth.css";
import "./styles/profile.css";
import "./styles/play.css";
import "./styles/online.css";
import "./styles/ingame-dialogs.css";
import "./styles/results.css";
import "./styles/local-setup.css";

// Gắn ứng dụng React vào phần tử #root do frontend/index.html cung cấp.
createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);
