import React from "react";
import ReactDOM from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import App from "./App";
import { AuthProvider } from "./context/AuthContext";
import "./styles/app.css";

const PHOTO_BACKGROUNDS = [
  { cssVar: "--bg-photo-landing", url: "/images/librario-landing.jpg" },
  { cssVar: "--bg-photo-auth", url: "/images/librario-auth.jpg" },
  { cssVar: "--bg-photo-app", url: "/images/librario-app.jpg" }
];

function enablePhotoBackgrounds() {
  const root = document.documentElement;
  PHOTO_BACKGROUNDS.forEach(({ cssVar, url }) => {
    const img = new Image();
    img.onload = () => root.style.setProperty(cssVar, `url("${url}")`);
    img.src = url;
  });
}

enablePhotoBackgrounds();

ReactDOM.createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <App />
      </AuthProvider>
    </BrowserRouter>
  </React.StrictMode>
);
