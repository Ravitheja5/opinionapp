import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

test("private dashboard reads bearer from URL fragment and uses private API", async () => {
  const source=await readFile(new URL("../src/app/private-dashboard/page.tsx",import.meta.url),"utf8");
  assert.match(source,/window\.location\.hash/);
  assert.match(source,/Authorization:\`Bearer \$\{value\}\`/);
  assert.match(source,/\/api\/private\/dashboard/);
});

test("unlock success screen provides open and copy private link actions", async () => {
  const source=await readFile(new URL("../src/app/unlock/[slug]/page.tsx",import.meta.url),"utf8");
  assert.match(source,/Open My Dashboard/);
  assert.match(source,/Copy Private Dashboard Link/);
  assert.match(source,/privateDashboardUrl/);
});

test("homepage Secret Code submit uses POST body and generic error", async () => {
  const source=await readFile(new URL("../src/app/page.tsx",import.meta.url),"utf8");
  assert.match(source,/\/api\/private\/dashboard\/access/);
  assert.match(source,/method:"POST"/);
  assert.match(source,/JSON\.stringify\(\{secretCode\}\)/);
  assert.match(source,/Invalid Secret Code\. Please try again\./);
  assert.doesNotMatch(source,/secretCode.*[?&]/);
});

test("creation success requires saved Secret Code and offers public sharing", async () => {
  const source=await readFile(new URL("../src/app/create/page.tsx",import.meta.url),"utf8");
  assert.match(source,/Copy Secret Code/);
  assert.match(source,/I have copied and safely saved my Secret Code\./);
  assert.match(source,/disabled=\{!savedCode\}/);
  assert.match(source,/WhatsApp Share/);
  assert.match(source,/IMPORTANT:/);
});

test("payment order uses retained Secret Code bearer authorization", async () => {
  const source=await readFile(new URL("../src/app/private-dashboard/page.tsx",import.meta.url),"utf8");
  assert.match(source,/\/api\/payments\/orders/);
  assert.match(source,/Authorization.*Bearer \$\{secretCode\}/);
  assert.match(source,/mirrorSlug:dashboard\.mirrorSlug/);
});
