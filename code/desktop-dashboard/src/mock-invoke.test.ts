import assert from "node:assert/strict";
import test from "node:test";
import { createMockInternals } from "./dev/mock-invoke.ts";

test("pratinjau membuka kunci dan menganggap sudah dikonfigurasi", async () => {
  const internals = createMockInternals();
  const status = (await internals.invoke("lock_status")) as { configured: boolean; unlocked: boolean };
  assert.equal(status.configured, true);
  assert.equal(status.unlocked, true);
});

test("perintah daftar mengembalikan larik kosong, bukan null", async () => {
  const internals = createMockInternals();
  const commands = ["get_notifications", "get_sos_alerts", "list_domain_history", "get_geofence_events"];
  const replies = await Promise.all(commands.map((command) => internals.invoke(command)));
  replies.forEach((reply) => assert.deepEqual(reply, []));
});

test("perintah yang tidak dikenal mengembalikan null tanpa melempar", async () => {
  const internals = createMockInternals();
  assert.equal(await internals.invoke("perintah_tidak_ada"), null);
});

test("balasan adalah salinan sehingga perubahan pemanggil tidak bocor", async () => {
  const internals = createMockInternals();
  const first = (await internals.invoke("list_paired_devices")) as unknown[];
  first.push({ token: "bocor" });
  const second = (await internals.invoke("list_paired_devices")) as unknown[];
  assert.equal(second.length, 1);
});
