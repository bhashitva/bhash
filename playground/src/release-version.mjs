// SPDX-License-Identifier: Apache-2.0
export function compilerRelease(catalog) {
  const section = catalog.split(/^## Standalone compiler\s*$/m)[1]?.split(/^## /m)[0];
  const version = section?.match(/^\| \[(\d+\.\d+\.\d+)\]\(https:\/\/github\.com\/bhashitva\/bhash\/releases\/tag\/bhash-\1\)/m)?.[1];
  if (!version) throw new Error('Missing current compiler release in DOWNLOADS.md');
  return version;
}

export function releaseHtml(template, version) {
  if (!/^\d+\.\d+\.\d+$/.test(version) || !template.includes('__BHASH_COMPILER_VERSION__')) {
    throw new Error('Invalid Playground release label template');
  }
  return template.replaceAll('__BHASH_COMPILER_VERSION__', version);
}
