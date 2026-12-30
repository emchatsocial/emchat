// Opens a backup the way a browser does and checks that the keys inside belong together.
// Usage: node check-keys.mjs <PIN> <keyring> <salt> <iterations>
const [pin, keyring, salt, iterations] = process.argv.slice(2);
const bytes = (text) => new Uint8Array(Buffer.from(text, 'base64'));
const [iv, locked] = keyring.split(':');
const base = await crypto.subtle.importKey('raw', new TextEncoder().encode(pin.normalize('NFKC')), 'PBKDF2', false, ['deriveKey']);
const key = await crypto.subtle.deriveKey({ name: 'PBKDF2', hash: 'SHA-256', salt: bytes(salt), iterations: Number(iterations) }, base, { name: 'AES-GCM', length: 256 }, false, ['decrypt']);
const ring = JSON.parse(new TextDecoder().decode(await crypto.subtle.decrypt({ name: 'AES-GCM', iv: bytes(iv) }, key, bytes(locked))));
const curve = { name: 'ECDH', namedCurve: 'P-256' };
for (const [spki, pkcs8] of Object.entries(ring.keys)) {
  const mine = await crypto.subtle.exportKey('jwk', await crypto.subtle.importKey('pkcs8', bytes(pkcs8), curve, true, ['deriveBits']));
  const open = await crypto.subtle.exportKey('jwk', await crypto.subtle.importKey('spki', bytes(spki), curve, true, []));
  if (mine.x !== open.x || mine.y !== open.y) throw new Error('The two halves of a key do not belong together');
}
console.log(`A browser can open this backup. Keys inside: ${Object.keys(ring.keys).length}`);
