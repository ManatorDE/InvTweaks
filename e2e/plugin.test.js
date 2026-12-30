// Tests the finished plugin on a real Paper server, with a real player.
// Environment:
//   SERVER_JAR   the Paper server
//   PLUGIN_JAR   the built plugin
//   PLAYER_VERSION   the Minecraft version for the player. Without it, all tests with a player are skipped.
import assert from 'node:assert/strict'
import { mkdir } from 'node:fs/promises'
import { resolve } from 'node:path'
import { after, before, beforeEach, describe, test } from 'node:test'

import mineflayer from 'mineflayer'
import { Vec3 } from 'vec3'

import { eventually, PaperServer } from './server.js'

const { SERVER_JAR, PLUGIN_JAR, PLAYER_VERSION } = process.env
assert.ok(SERVER_JAR && PLUGIN_JAR, 'SERVER_JAR and PLUGIN_JAR have to be set')

const results = resolve('results')
const withPlayer = { skip: PLAYER_VERSION ? false : 'the player does not support this Minecraft version yet' }

// Slots of the player inventory as Mineflayer counts them
const HELMET_SLOT = 5
const FIRST_STORAGE_SLOT = 9
const FIRST_HOTBAR_SLOT = 36

let server
let steve

before(async () => {
  await mkdir(results, { recursive: true })
  server = await PaperServer.create(resolve(SERVER_JAR), resolve(PLUGIN_JAR))
  await server.start()
})

after(async () => {
  steve?.end()
  await server?.stop().catch(error => server.lines.push(String(error)))
  await server?.saveLog(resolve(results, 'server.log'))
})

describe('console', () => {
  test('settings of version 0.0.3 are taken over', async () => {
    const config = await server.file('plugins/InvTweaks/config.yml')
    assert.match(config, /^ {2}chest: true$/m)
    assert.match(config, /^ {2}barrel: false$/m)
    assert.match(config, /^ {2}shulker-box: true$/m)
    assert.doesNotMatch(config, /Toggle-/)
  })

  test('settings are changed and saved', async () => {
    await server.command('invtweaks togglechestsorting', 'Chest sorting is now off.')
    assert.match(await server.file('plugins/InvTweaks/config.yml'), /^ {2}chest: false$/m)

    await server.command('invtweaks togglechestsorting', 'Chest sorting is now on.')
    await server.command('invtweaks togglebarrelsorting', 'Barrel sorting is now on.')
    await server.command('invtweaks reload', 'The config was reloaded.')
  })

  test('commands for players are refused', async () => {
    await server.command('sort', 'Only players can use this command.')
    await server.command('stash', 'Only players can use this command.')
  })
})

describe('player', withPlayer, () => {
  /** A free place for a container next to the player */
  let place

  before(async () => {
    if (!PLAYER_VERSION) return
    steve = mineflayer.createBot({ host: '127.0.0.1', port: server.port, username: 'Steve', auth: 'offline', version: PLAYER_VERSION })
    steve.on('error', error => server.lines.push(`[player] ${error}`))
    steve.on('kicked', reason => server.lines.push(`[player] kicked: ${JSON.stringify(reason)}`))
    await eventually('Steve to join', () => steve.entity, 60_000)
    await steve.waitForChunksToLoad()
    place = steve.entity.position.floored().offset(2, 0, 0)
  })

  beforeEach(async () => {
    if (!PLAYER_VERSION) return
    await server.command('clear Steve')
    await server.command(`fill ${place.x} ${place.y} ${place.z} ${place.x} ${place.y} ${place.z + 1} minecraft:air`)
    steve.setQuickBarSlot(0)
    await eventually('an empty inventory', () => steve.inventory.items().length === 0)
  })

  const coordinates = () => `${place.x} ${place.y} ${place.z}`
  const slot = index => {
    const item = steve.inventory.slots[index]
    return item ? `${item.name} ${item.count}` : 'empty'
  }

  /** Puts an item into the inventory. The slots are counted as on the server, the hotbar is 0 to 8. */
  async function give (index, item, count, components = '') {
    await server.command(`item replace entity Steve container.${index} with minecraft:${item}${components} ${count}`)
    const clientIndex = index < 9 ? FIRST_HOTBAR_SLOT + index : index
    await eventually(`${item} in slot ${index}`, () => slot(clientIndex) === `${item} ${count}`)
  }

  async function placeChest (items) {
    await server.command(`setblock ${coordinates()} minecraft:chest`)
    for (const [index, item, count] of items) {
      await server.command(`item replace block ${coordinates()} container.${index} with minecraft:${item} ${count}`)
    }
    await eventually('the chest', () => steve.blockAt(place)?.name === 'chest')
  }

  /** Opens the chest, returns what is in it and closes it again */
  async function lookIntoChest () {
    const window = await steve.openContainer(steve.blockAt(place))
    const items = window.containerItems().map(item => `${item.slot}: ${item.name} ${item.count}`)
    window.close()
    return items
  }

  test('sorts the inventory with /sort, but not the hotbar', async () => {
    await give(1, 'stone', 5)
    await give(14, 'diamond_sword', 1)
    await give(20, 'stone', 10)
    await give(35, 'stone', 7)

    steve.chat('/sort')

    await eventually('the sorted inventory', () => slot(FIRST_STORAGE_SLOT) === 'stone 17')
    assert.equal(slot(FIRST_STORAGE_SLOT + 1), 'diamond_sword 1')
    assert.equal(slot(FIRST_HOTBAR_SLOT + 1), 'stone 5')
    assert.equal(steve.inventory.items().length, 3)
  })

  test('sorts a chest when it is closed', async () => {
    await placeChest([[3, 'diamond_sword', 1], [10, 'stone', 3], [26, 'stone', 4]])

    assert.deepEqual(await lookIntoChest(), ['3: diamond_sword 1', '10: stone 3', '26: stone 4'])
    assert.deepEqual(await lookIntoChest(), ['0: stone 7', '1: diamond_sword 1'])
  })

  test('sorts a chest with a shift and right click on an empty slot', async () => {
    await placeChest([[10, 'stone', 3], [26, 'stone', 4]])
    const window = await steve.openContainer(steve.blockAt(place))

    await steve.clickWindow(5, 1, 1)

    await eventually('the sorted chest', () => window.slots[0]?.count === 7)
    window.close()
  })

  test('refills the hand after the last block', async () => {
    await give(0, 'stone', 1)
    await give(22, 'stone', 30)

    await steve.placeBlock(steve.blockAt(place.offset(0, -1, 0)), new Vec3(0, 1, 0))

    await eventually('the refilled hand', () => slot(FIRST_HOTBAR_SLOT) === 'stone 30')
    assert.equal(slot(22), 'empty')
  })

  test('refills the hand after the last food', async () => {
    // Can be eaten without being hungry
    await give(0, 'golden_apple', 1)
    await give(22, 'golden_apple', 5)

    await steve.consume()

    await eventually('the refilled hand', () => slot(FIRST_HOTBAR_SLOT) === 'golden_apple 5')
    assert.equal(slot(22), 'empty')
  })

  test('replaces a broken tool', async () => {
    await server.command(`setblock ${coordinates()} minecraft:stone`)
    await eventually('the stone', () => steve.blockAt(place)?.name === 'stone')
    await give(0, 'wooden_pickaxe', 1, '[damage=58]')
    await give(22, 'wooden_pickaxe', 1)

    await steve.dig(steve.blockAt(place))

    await eventually('the spare to leave the inventory', () => slot(22) === 'empty')
    await eventually('the new tool', () => slot(FIRST_HOTBAR_SLOT) === 'wooden_pickaxe 1')
  })

  test('keeps the item in the hand when armor breaks', async () => {
    await give(0, 'diamond_sword', 1)
    await give(22, 'leather_helmet', 1)
    await server.command('item replace entity Steve armor.head with minecraft:leather_helmet[damage=54]')
    await eventually('the helmet', () => slot(HELMET_SLOT) === 'leather_helmet 1')

    await server.command('damage Steve 8 minecraft:cactus')

    await eventually('the helmet to break', () => slot(HELMET_SLOT) === 'empty')
    // The plugin reacts one tick later
    await steve.waitForTicks(10)
    assert.equal(slot(FIRST_HOTBAR_SLOT), 'diamond_sword 1')
    assert.equal(slot(22), 'leather_helmet 1')
  })

  test('moves items into a chest nearby with /stash', async () => {
    await placeChest([[0, 'stone', 1]])
    await give(15, 'stone', 12)
    await give(16, 'dirt', 4)

    steve.chat('/stash')

    await eventually('the stone to leave the inventory', () => slot(15) === 'empty')
    assert.equal(slot(16), 'dirt 4')
    assert.deepEqual(await lookIntoChest(), ['0: stone 13'])
  })

  test('moves items into both halves of a double chest', async () => {
    await server.command(`setblock ${coordinates()} minecraft:chest[facing=west,type=right]`)
    await server.command(`setblock ${place.x} ${place.y} ${place.z + 1} minecraft:chest[facing=west,type=left]`)
    for (const half of [coordinates(), `${place.x} ${place.y} ${place.z + 1}`]) {
      for (let index = 0; index < 27; index++) {
        await server.command(`item replace block ${half} container.${index} with minecraft:stone 63`)
      }
    }
    await eventually('the chest', () => steve.blockAt(place)?.name === 'chest')
    await give(15, 'stone', 54)

    steve.chat('/stash')

    await eventually('the stone to leave the inventory', () => slot(15) === 'empty')
    const items = await lookIntoChest()
    assert.equal(items.length, 54)
    assert.ok(items.every(item => item.endsWith('stone 64')), items.join(', '))
  })
})

describe('restart', () => {
  test('keeps the settings', async () => {
    await server.stop()
    await server.start()

    await server.command('invtweaks togglebarrelsorting', 'Barrel sorting is now off.')
  })

  test('the plugin caused no errors', async () => {
    await server.stop()

    assert.deepEqual(server.problems(), [])
  })
})
