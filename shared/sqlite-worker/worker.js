import sqlite3InitModule from "@sqlite.org/sqlite-wasm"

const STORAGE_NAME = "costsplitter-storage"

const databases = new Map()
const statements = new Map()
let lastId = 0

const holdStorageLock = () =>
  new Promise((resolve) => {
    navigator.locks.request(STORAGE_NAME, () => {
      resolve()
      return new Promise(() => {})
    })
  })

const openStorage = async () => {
  await holdStorageLock()
  const sqlite3 = await sqlite3InitModule()
  const pool = await sqlite3.installOpfsSAHPoolVfs({ name: STORAGE_NAME })
  return { sqlite3, pool }
}

let storagePromise = null

const storage = () => {
  storagePromise ??= openStorage()
  return storagePromise
}

const open = async ({ fileName }) => {
  const { pool } = await storage()
  const databaseId = ++lastId
  databases.set(databaseId, new pool.OpfsSAHPoolDb(`/${fileName}`))
  return { databaseId }
}

const prepare = ({ databaseId, sql }) => {
  const statement = databases.get(databaseId).prepare(sql)
  const statementId = ++lastId
  statements.set(statementId, statement)
  return {
    statementId,
    parameterCount: statement.parameterCount,
    columnNames: statement.columnCount > 0 ? statement.getColumnNames([]) : []
  }
}

const step = async ({ statementId, bindings }) => {
  const { sqlite3 } = await storage()
  const statement = statements.get(statementId)
  statement.reset(true)
  bindings.forEach((value, index) => statement.bind(index + 1, value))
  const rows = []
  const columnTypes = []
  while (statement.step()) {
    if (rows.length === 0) {
      for (let column = 0; column < statement.columnCount; column++) {
        columnTypes.push(sqlite3.capi.sqlite3_column_type(statement, column))
      }
    }
    rows.push(statement.get([]))
  }
  statement.reset()
  return { rows, columnTypes }
}

const close = ({ statementId, databaseId }) => {
  if (statementId != null) {
    statements.get(statementId)?.finalize()
    statements.delete(statementId)
  }
  if (databaseId != null) {
    databases.get(databaseId)?.close()
    databases.delete(databaseId)
  }
}

const commands = { open, prepare, step, close }

self.onmessage = async ({ data: { id, data } }) => {
  try {
    const result = await commands[data.cmd](data)
    if (data.cmd !== "close") {
      self.postMessage({ id, data: result })
    }
  } catch (error) {
    self.postMessage({ id, error: error?.message ?? String(error) })
  }
}
