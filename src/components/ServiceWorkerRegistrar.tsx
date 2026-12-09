"use client";

import { useEffect } from "react";

const CURRENT_CACHE = "partshop-static-v2";

export default function ServiceWorkerRegistrar() {
  useEffect(() => {
    if (typeof window === "undefined" || !("serviceWorker" in navigator)) return;

    navigator.serviceWorker
      .register("/sw.js", { updateViaCache: "none" })
      .then((registration) => registration.update())
      .catch(() => {});

    if ("caches" in window) {
      caches
        .keys()
        .then((keys) =>
          Promise.all(
            keys.filter((key) => key !== CURRENT_CACHE).map((key) => caches.delete(key))
          )
        )
        .catch(() => {});
    }
  }, []);

  return null;
}
