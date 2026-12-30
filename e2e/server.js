// Starts a real Paper server with the plugin in a temporary folder and talks to its console.
import { spawn } from 'node:child_process'
import { once } from 'node:events'
import { appendFile, copyFile, mkdir, mkdtemp, readFile, writeFile } from 'node:fs/promises'
import { createServer } from 'node:net'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { setTimeout as sleep } from 'node:timers/promises'

async function freePort () {
  const socket = createServer().listen(0, '127.0.0.1')
  await once(socket, 'listening')
  const { port } = socket.address()
  socket.close()
  await once(socket, 'close')
  return port
}

/** Repeats a check until it returns something truthy */
export async function eventually (description, check, timeout = 15_000) {
  const end = Date.now() + timeout
  while (Date.now() < end) {
    const result = await check()
    if (result) return result
    await sleep(100)
  }
  throw new Error(`Timed out waiting for: ${description}`)
}

export class PaperServer {
  lines = []

  /** Creates the folder of the server. Running it accepts the Minecraft EULA. */
  static async create (serverJar, pluginJar) {
    const server = new PaperServer()
    server.jar = serverJar
    server.folder = await mkdtemp(join(tmpdir(), 'invtweaks-e2e-'))
    server.port = await freePort()

    await mkdir(join(server.folder, 'plugins/InvTweaks'), { recursive: true })
    await copyFile(pluginJar, join(server.folder, 'plugins/InvTweaks.jar'))
    await writeFile(join(server.folder, 'eula.txt'), 'eula=true\n')
    // The format of version 0.0.3, with other settings than the default
    await writeFile(join(server.folder, 'plugins/InvTweaks/config.yml'), [
      'Toggle-Chest-Sorting: true',
      'Toggle-Barrel-Sorting: false',
      'Toggle-Shulker-Box-Sorting: true',
      'Toggle-Ender-Chest-Sorting: false',
      ''
    ].join('\n'))
    // Test servers must not show up in the statistics of the plugin
    await mkdir(join(server.folder, 'plugins/bStats'), { recursive: true })
    await writeFile(join(server.folder, 'plugins/bStats/config.yml'), 'enabled: false\nserverUuid: 00000000-0000-0000-0000-000000000000\n')
    await writeFile(join(server.folder, 'server.properties'), [
      'server-ip=127.0.0.1',
      `server-port=${server.port}`,
      'online-mode=false',
      'enforce-secure-profile=false',
      'level-type=minecraft\\:flat',
      'generate-structures=false',
      'spawn-monsters=false',
      'gamemode=survival',
      'difficulty=peaceful',
      'spawn-protection=0',
      'view-distance=2',
      'simulation-distance=2',
      // An empty server would pause
      'pause-when-empty-seconds=-1',
      ''
    ].join('\n'))
    return server
  }

  async start () {
    const start = this.lines.length
    this.process = spawn('java', ['-Xmx1500M', '-Dterminal.jline=false', '-Dterminal.ansi=false', '-jar', this.jar, '--nogui'],
      { cwd: this.folder, stdio: ['pipe', 'pipe', 'pipe'] })
    this.exit = once(this.process, 'exit')
    for (const stream of [this.process.stdout, this.process.stderr]) {
      let rest = ''
      stream.setEncoding('utf8').on('data', data => {
        const parts = (rest + data).split(/\r?\n/)
        rest = parts.pop()
        this.lines.push(...parts.map(line => line.replace(/\x1b\[[\d;]*m|\u00a7./g, '')))
      })
    }
    await eventually('the server to start', () => {
      if (this.process.exitCode !== null) throw new Error(`The server stopped:\n${this.lines.slice(-60).join('\n')}`)
      return this.lines.slice(start).some(line => /Done \([\d.,]+s\)!/.test(line))
    }, 240_000)
  }

  /** Runs a console command and waits for the expected answer */
  async command (command, answer) {
    const start = this.lines.length
    this.process.stdin.write(`${command}\n`)
    if (answer) {
      await eventually(`"${answer}" after "${command}"`, () => this.lines.slice(start).some(line => line.includes(answer)))
    }
  }

  async stop () {
    if (!this.process || this.process.exitCode !== null) return
    this.process.stdin.write('stop\n')
    const stopped = await Promise.race([this.exit.then(() => true), sleep(60_000, false, { ref: false })])
    if (!stopped) {
      this.process.kill('SIGKILL')
      throw new Error('The server did not stop')
    }
  }

  file (path) {
    return readFile(join(this.folder, path), 'utf8')
  }

  /** All lines that point to an error in the plugin */
  problems () {
    return this.lines.filter(line => /de\.manator\.invtweaks|(Could not (load|pass event)|Error occurred while (en|dis)abling|Unhandled exception).*InvTweaks/i.test(line))
  }

  async saveLog (file) {
    await appendFile(file, this.lines.join('\n') + '\n')
  }
}
