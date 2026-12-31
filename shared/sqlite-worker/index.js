export const createSQLiteWorker = () =>
  new Worker(new URL("./worker.js", import.meta.url), { type: "module" })
