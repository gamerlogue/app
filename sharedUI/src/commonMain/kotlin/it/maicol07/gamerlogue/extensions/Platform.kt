package it.maicol07.gamerlogue.extensions

import io.github.kdroidfilter.platformtools.Platform

/**
 * Android 13
 */
private const val AndroidPerAppLanguageApiLevel = 33

/**
 * The version of the platform (e.g., Android API level)
 */
expect val Platform.version: Int

fun Platform.supportsSystemAppLanguage() = this == Platform.IOS_NATIVE || (this == Platform.ANDROID && version >= AndroidPerAppLanguageApiLevel)
