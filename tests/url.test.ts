import test from "node:test";
import assert from "node:assert/strict";
import { absoluteUrl, getAppBaseUrl } from "../src/lib/url";

test("getAppBaseUrl trims trailing slashes from configuration", () => {
  const previous = process.env.NEXT_PUBLIC_APP_URL;
  try {
    process.env.NEXT_PUBLIC_APP_URL = "https://partshops.ir///";
    assert.equal(getAppBaseUrl(), "https://partshops.ir");
  } finally {
    if (previous === undefined) delete process.env.NEXT_PUBLIC_APP_URL;
    else process.env.NEXT_PUBLIC_APP_URL = previous;
  }
});

test("getAppBaseUrl falls back when unset", () => {
  const previous = process.env.NEXT_PUBLIC_APP_URL;
  try {
    delete process.env.NEXT_PUBLIC_APP_URL;
    assert.equal(getAppBaseUrl("https://fallback.test/"), "https://fallback.test");
    assert.equal(getAppBaseUrl(), "http://localhost:3000");
  } finally {
    if (previous === undefined) delete process.env.NEXT_PUBLIC_APP_URL;
    else process.env.NEXT_PUBLIC_APP_URL = previous;
  }
});

test("absoluteUrl joins paths with a single slash", () => {
  const previous = process.env.NEXT_PUBLIC_APP_URL;
  try {
    process.env.NEXT_PUBLIC_APP_URL = "https://partshops.ir";
    assert.equal(absoluteUrl("api/health"), "https://partshops.ir/api/health");
    assert.equal(absoluteUrl("/api/health"), "https://partshops.ir/api/health");
  } finally {
    if (previous === undefined) delete process.env.NEXT_PUBLIC_APP_URL;
    else process.env.NEXT_PUBLIC_APP_URL = previous;
  }
});
