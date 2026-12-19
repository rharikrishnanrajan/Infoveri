import { copyFile, mkdir } from 'node:fs/promises'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const scriptDir = dirname(fileURLToPath(import.meta.url))
const frontendDir = resolve(scriptDir, '..')
const repoDir = resolve(frontendDir, '..')
const sourceDir = resolve(repoDir, 'legal')
const targetDir = resolve(frontendDir, 'public', 'legal')

const FILES = [
  ['TERMS_AND_CONDITIONS.md', 'TERMS_AND_CONDITIONS.md'],
  ['PRIVACY_POLICY.md', 'PRIVACY_POLICY.md'],
]

async function main() {
  await mkdir(targetDir, { recursive: true })
  for (const [sourceName, targetName] of FILES) {
    const source = resolve(sourceDir, sourceName)
    const target = resolve(targetDir, targetName)
    await copyFile(source, target)
    console.log(`[sync-legal] ${sourceName} -> public/legal/${targetName}`)
  }
}

main().catch((error) => {
  console.error(`[sync-legal] Failed: ${error.message}`)
  process.exitCode = 1
})
