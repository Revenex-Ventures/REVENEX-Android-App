import assert from 'node:assert/strict';
import { test } from 'node:test';
import { readFile } from 'node:fs/promises';
import { handleCors } from '../functions/_shared/cors.mjs';

test('approved browser preflight succeeds without invoking a business handler', async () => {
  let invoked = false;
  const response = await handleCors(new Request('https://example.test/function', {
    method: 'OPTIONS', headers: { origin: 'https://admin.example.test',
      'access-control-request-method': 'POST', 'access-control-request-headers': 'authorization, apikey, content-type' },
  }), 'https://admin.example.test', () => { invoked = true; return new Response(); });
  assert.equal(response.status, 204);
  assert.equal(response.headers.get('access-control-allow-origin'), 'https://admin.example.test');
  assert.equal(invoked, false);
});

test('foreign browser origin is rejected before business processing', async () => {
  let invoked = false;
  const response = await handleCors(new Request('https://example.test/function', {
    method: 'POST', headers: { origin: 'https://foreign.example.test' },
  }), 'https://admin.example.test', () => { invoked = true; return new Response(); });
  assert.equal(response.status, 403);
  assert.equal(invoked, false);
});

test('native and webhook calls retain business authentication and status', async () => {
  const response = await handleCors(new Request('https://example.test/function', { method: 'POST' }), '',
    () => Response.json({ message: 'Authentication required' }, { status: 401 }));
  assert.equal(response.status, 401);
  assert.equal(response.headers.get('access-control-allow-origin'), null);
});

test('document and payment hosts both apply the reviewed origin policy', async () => {
  for (const name of ['inspect-document', 'razorpay-payments']) {
    const source = await readFile(new URL(`../functions/${name}/index.ts`, import.meta.url), 'utf8');
    assert.match(source, /handleCors/);
    assert.match(source, /ADMIN_ALLOWED_ORIGINS/);
  }
});
