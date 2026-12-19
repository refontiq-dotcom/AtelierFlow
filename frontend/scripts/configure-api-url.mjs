import { writeFile } from 'node:fs/promises';

const apiBaseUrl = process.env.ATELIERFLOW_API_BASE_URL?.trim();

if (!apiBaseUrl) {
  throw new Error('ATELIERFLOW_API_BASE_URL is required for a production frontend build.');
}

let parsed;
try {
  parsed = new URL(apiBaseUrl);
} catch {
  throw new Error('ATELIERFLOW_API_BASE_URL must be a valid absolute URL.');
}

if (parsed.protocol !== 'https:' || parsed.username || parsed.password || parsed.search || parsed.hash) {
  throw new Error('ATELIERFLOW_API_BASE_URL must be an HTTPS URL without credentials, query, or hash.');
}

const normalized = apiBaseUrl.replace(/\\/+$/, '');
const content = `/** Generated at build time. Do not commit deployment-specific URLs here. */
export const environment = {
  production: true,
  apiBaseUrl: ${JSON.stringify(normalized)}
};
`;

await writeFile(new URL('../src/environments/environment.ts', import.meta.url), content, 'utf8');
console.log('Production API URL configured.');
