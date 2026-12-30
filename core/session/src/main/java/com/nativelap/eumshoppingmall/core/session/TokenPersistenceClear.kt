package com.nativelap.eumshoppingmall.core.session

/** Clears ciphertext or invalidates its encryption key when the preference commit cannot be persisted. */
internal fun clearTokenPersistence(
    clearPreferences: () -> Boolean,
    invalidateKey: () -> Unit,
    onCleared: () -> Unit,
) {
    val clearFailure = try {
        if (clearPreferences()) {
            onCleared()
            return
        }
        IllegalStateException("Unable to clear secure token preferences")
    } catch (failure: Exception) {
        failure
    }

    try {
        invalidateKey()
    } catch (invalidationFailure: Exception) {
        clearFailure.addSuppressed(invalidationFailure)
        throw clearFailure
    }
    onCleared()
}
