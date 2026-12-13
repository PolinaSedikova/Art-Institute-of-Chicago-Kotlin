// В dev-режиме Kotlin/Wasm подключает EvalSourceMapDevToolPlugin: webpack
// оборачивает модули в eval(), а внутри eval() нельзя использовать import.meta.
// import.meta попадает в бандл из node-ветки зависимостей (Coil/ktor),
// поэтому убираем eval-плагин и используем обычные source-map.
config.devtool = "source-map"
config.plugins = (config.plugins || []).filter(
  (plugin) => plugin?.constructor?.name !== "EvalSourceMapDevToolPlugin"
)
