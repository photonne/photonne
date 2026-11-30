package com.photonne.app.ui.selection

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Resultado de una acción en bloque repetida elemento a elemento. */
data class BulkOutcome(
    val succeeded: List<String>,
    val failed: List<String>,
) {
    val total: Int get() = succeeded.size + failed.size
}

/**
 * Una acción en bloque en una sola petición cuando el servidor tiene el lote
 * ([batch] devuelve su resultado, servidor 2.18+), o con [runBulk] elemento a
 * elemento cuando no ([batch] devuelve null). Si la petición del lote falla
 * entera, fallan todos.
 */
suspend fun runBatchOrEach(
    ids: List<String>,
    batch: suspend (List<String>) -> com.photonne.app.data.api.BatchResult?,
    action: suspend (String) -> Unit,
): BulkOutcome {
    if (ids.isEmpty()) return BulkOutcome(emptyList(), emptyList())
    val result = try {
        batch(ids)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        return BulkOutcome(emptyList(), ids)
    } ?: return runBulk(ids, action = action)
    return BulkOutcome(result.succeeded, result.failed.map { it.id })
}

/**
 * Repite una llamada de un solo elemento sobre [ids] con [concurrency]
 * peticiones a la vez (como el favorito en bloque), para las acciones sin
 * lote en el servidor. Un fallo no corta el lote; se cuenta y se sigue. Una
 * cancelación sí se propaga.
 */
suspend fun runBulk(
    ids: List<String>,
    concurrency: Int = 4,
    action: suspend (String) -> Unit,
): BulkOutcome {
    if (ids.isEmpty()) return BulkOutcome(emptyList(), emptyList())
    val gate = Semaphore(concurrency.coerceAtLeast(1))
    val results = coroutineScope {
        ids.map { id ->
            async {
                gate.withPermit {
                    try {
                        action(id)
                        id to true
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        id to false
                    }
                }
            }
        }.awaitAll()
    }
    return BulkOutcome(
        succeeded = results.filter { it.second }.map { it.first },
        failed = results.filterNot { it.second }.map { it.first }
    )
}
