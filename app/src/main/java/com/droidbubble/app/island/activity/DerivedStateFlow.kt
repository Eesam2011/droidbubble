package com.droidbubble.app.island.activity

import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * A1.9: a read-only view of another StateFlow. Its [value] is worked out on every read, so it is
 * never behind its source (unlike `stateIn`, which updates on the next dispatch). The island's old
 * single slots are views of the store's projection this way, so there is one source of truth.
 */
@OptIn(ExperimentalForInheritanceCoroutinesApi::class)
class DerivedStateFlow<S, T>(
    private val source: StateFlow<S>,
    private val transform: (S) -> T,
) : StateFlow<T> {
    override val value: T get() = transform(source.value)
    override val replayCache: List<T> get() = listOf(value)

    override suspend fun collect(collector: FlowCollector<T>): Nothing {
        source.map(transform).distinctUntilChanged().collect(collector)
        awaitCancellation()
    }
}
