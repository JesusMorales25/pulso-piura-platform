/* eslint-disable @typescript-eslint/no-require-imports -- Tests run directly in Node. */
const { test } = require("node:test");
const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const { join } = require("node:path");
const { runInNewContext } = require("node:vm");
const ts = require("typescript");

test("polling pauses while hidden, refreshes on return and cleans up", () => {
  const callbacks = new Map();
  let tick;
  let active = true;
  const document = {
    hidden: true,
    addEventListener: (name, listener) => callbacks.set(name, listener),
    removeEventListener: (name, listener) => {
      assert.equal(callbacks.get(name), listener);
      callbacks.delete(name);
    },
  };
  const window = {
    setInterval: (listener, ms) => {
      assert.equal(ms, 8000);
      tick = listener;
      return 42;
    },
    clearInterval: (number) => {
      assert.equal(number, 42);
      active = false;
    },
  };
  const exported = {};
  runInNewContext(
    ts.transpileModule(
      readFileSync(join(__dirname, "../lib/visible-poll.ts"), "utf8"),
      {
        compilerOptions: { module: ts.ModuleKind.CommonJS },
      },
    ).outputText,
    { exports: exported, document, window },
  );
  let calls = 0;
  const stop = exported.pollWhileVisible(() => calls++, 8000);
  tick();
  assert.equal(calls, 0);
  document.hidden = false;
  callbacks.get("visibilitychange")();
  tick();
  assert.equal(calls, 2);
  document.hidden = true;
  callbacks.get("visibilitychange")();
  tick();
  assert.equal(calls, 2);
  stop();
  assert.equal(active, false);
  assert.equal(callbacks.size, 0);
});
