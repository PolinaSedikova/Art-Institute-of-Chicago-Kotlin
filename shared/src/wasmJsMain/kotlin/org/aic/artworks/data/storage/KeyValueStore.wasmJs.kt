package org.aic.artworks.data.storage

// localStorage может быть запрещён настройками приватности или квотой,
// поэтому каждое обращение завёрнуто в try/catch и не роняет приложение.

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmHasItem(key: String): Boolean = js("""
    (function() {
        try {
            return window.localStorage.getItem(key) !== null;
        } catch (e) {
            return false;
        }
    })()
""")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmGetItem(key: String): String = js("""
    (function() {
        try {
            return window.localStorage.getItem(key) || '';
        } catch (e) {
            return '';
        }
    })()
""")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmSetItem(key: String, value: String): Unit = js("""{
    try {
        window.localStorage.setItem(key, value);
    } catch (e) {
        console.error(e);
    }
}""")

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun wasmRemoveItem(key: String): Unit = js("""{
    try {
        window.localStorage.removeItem(key);
    } catch (e) {
        console.error(e);
    }
}""")

private class WasmKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? =
        if (wasmHasItem(key)) wasmGetItem(key) else null

    override fun putString(key: String, value: String) {
        wasmSetItem(key, value)
    }

    override fun remove(key: String) {
        wasmRemoveItem(key)
    }
}

actual fun createKeyValueStore(): KeyValueStore = WasmKeyValueStore()
