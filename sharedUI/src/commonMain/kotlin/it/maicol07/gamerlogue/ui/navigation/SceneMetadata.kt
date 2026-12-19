package it.maicol07.gamerlogue.ui.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import io.github.fopwoc.nav3ksp.annotation.BranchEntryMetadata

/*
 * Shared scene metadata for feature destinations. nav3ksp resolves `@Branch(metadata = …)` by
 * type, so each of these has to be a top-level object; they are shared across branches rather than
 * written one per destination.
 */

/** Left pane of the adaptive list-detail scene. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
object ListPaneMetadata : BranchEntryMetadata {
    override fun metadata(): Map<String, Any> = ListDetailSceneStrategy.listPane()
}

/** Right pane of the adaptive list-detail scene. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
object DetailPaneMetadata : BranchEntryMetadata {
    override fun metadata(): Map<String, Any> = ListDetailSceneStrategy.detailPane()
}

/** Outside the list-detail scene, on a page of its own. nav3ksp needs it spelled out: omitted, it emits `Nothing.metadata()`. */
object NoPaneMetadata : BranchEntryMetadata {
    override fun metadata(): Map<String, Any> = emptyMap()
}
