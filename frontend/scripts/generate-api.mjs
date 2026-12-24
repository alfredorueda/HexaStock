// Reads the OpenAPI document of the running application and writes the TypeScript types.
//   npm run generate:api                      (backend on http://localhost:8081)
//   HEXASTOCK_API=http://host:port npm run generate:api
import { writeFile } from 'node:fs/promises';
import openapiTS, { astToString } from 'openapi-typescript';

const base = process.env.HEXASTOCK_API ?? 'http://localhost:8081';
const response = await fetch(`${base}/api-docs`);
if (!response.ok) throw new Error(`GET ${base}/api-docs answered ${response.status}`);
const document = await response.json();

const types = astToString(await openapiTS(document));
const header = '// Generated from /api-docs by scripts/generate-api.mjs. Do not edit by hand.\n\n';
await writeFile(new URL('../src/api/schema.d.ts', import.meta.url), header + types);
console.log('Wrote src/api/schema.d.ts');
