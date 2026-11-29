import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { Miniflare } from 'miniflare'
import { handleApi } from '../src/api.js'
import { passwordHash, ITERATIONS } from '../src/auth.js'

test('password changes persist, validate the current password and revoke every old session', async t => {
  const mf = new Miniflare({ modules: true, script: 'export default { fetch() { return new Response("OK") } }', d1Databases: ['DB'] })
  t.after(() => mf.dispose())
  const DB = await mf.getD1Database('DB')
  for (const file of ['0001_blog.sql', '0002_interactions.sql', '0004_admin_credentials.sql']) {
    const sql = await readFile(new URL(`../migrations/${file}`, import.meta.url), 'utf8')
    await DB.batch(sql.split(';').filter(s => s.trim()).map(s => DB.prepare(s)))
  }
  const salt = 'a'.repeat(32)
  const original = 'original-password-123'
  const replacement = ' new-password-456 '
  const env = { DB, BLOG_ADMIN_USERNAME: 'owner', BLOG_JWT_SECRET: 'x'.repeat(48),
    BLOG_ADMIN_PASSWORD_HASH: `${ITERATIONS}:${salt}:${await passwordHash(original, salt)}` }
  let ip = 0
  const call = async (path, data, token, runtime = env) => {
    const response = await handleApi(new Request(`https://blog.example/api${path}`, {
      method: data ? 'POST' : 'GET',
      headers: { 'Content-Type': 'application/json', 'CF-Connecting-IP': `test-${++ip}`, ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      body: data ? JSON.stringify(data) : undefined
    }), runtime)
    return { status: response.status, ...(await response.json()) }
  }
  const login = password => call('/auth/login', { username: 'owner', password })
  const token = (await login(original)).data.token
  const change = (currentPassword, newPassword, confirmPassword = newPassword, auth = token) =>
    call('/auth/password', { currentPassword, newPassword, confirmPassword }, auth)
  assert.equal((await change(original, replacement, replacement, '')).status, 401)
  assert.equal((await change('wrong', replacement)).status, 400)
  assert.equal((await change(original, 'short')).status, 400)
  assert.equal((await change(original, '密'.repeat(25))).status, 400)
  assert.equal((await change(original, replacement, 'different')).status, 400)
  assert.equal((await change(original, original)).status, 400)
  assert.equal((await change(original, replacement)).status, 200)
  const persisted = await DB.prepare('SELECT password_hash FROM admin_credentials WHERE username=?').bind('owner').first()
  assert.notEqual(persisted.password_hash, replacement)
  assert.equal((await call('/auth/me', undefined, token)).status, 401)
  assert.equal((await login(original)).status, 401)
  assert.equal((await login(replacement)).status, 200)
  // A fresh environment uses the persisted password after a deployment/restart.
  const newToken = (await call('/auth/login', { username: 'owner', password: replacement }, undefined, { ...env })).data.token
  assert.equal((await call('/auth/me', undefined, newToken)).status, 200)
  // Explicitly rotating the bootstrap secret remains an administrator recovery path.
  const recovery = { ...env, BLOG_ADMIN_PASSWORD_HASH: `${ITERATIONS}:${salt}:${await passwordHash('recovery-password-789', salt)}` }
  assert.equal((await call('/auth/me', undefined, newToken, recovery)).status, 401)
  assert.equal((await call('/auth/login', { username: 'owner', password: 'recovery-password-789' }, undefined, recovery)).status, 200)
})
