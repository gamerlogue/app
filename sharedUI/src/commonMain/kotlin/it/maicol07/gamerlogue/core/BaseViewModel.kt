package it.maicol07.gamerlogue.core

import androidx.lifecycle.ViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Base class for every ViewModel in the app.
 *
 * Centralizes the [ViewModel] + [KoinComponent] combination so that:
 *  - dependencies can be resolved with `by inject()`,
 *  - screen state survives configuration changes through [androidx.lifecycle.viewModelScope].
 *
 * ViewModels expose their state as an immutable `StateFlow<XxxUiState>` and receive
 * navigation as callbacks from the screen, so they hold no navigation dependency.
 */
@Suppress("AbstractClassCanBeConcreteClass") // A base class only.
abstract class BaseViewModel : ViewModel(), KoinComponent {
    private val exceptionReporter: ExceptionReporter by inject()

    protected suspend fun <T> safeRequest(request: suspend () -> T) = exceptionReporter.safeRequest(request)

    protected suspend fun <T> safeRequest(expectedErrorCodes: Set<String>, request: suspend () -> T) =
        exceptionReporter.safeRequest(expectedErrorCodes, request)

    protected suspend fun <T> safeRequest(isExpected: (String) -> Boolean, request: suspend () -> T) =
        exceptionReporter.safeRequest(isExpected, request)
}
