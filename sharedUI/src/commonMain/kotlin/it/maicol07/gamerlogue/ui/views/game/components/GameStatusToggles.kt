package it.maicol07.gamerlogue.ui.views.game.components

import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__add_to_backlog
import gamerlogue.sharedui.generated.resources.library__add_to_collection
import gamerlogue.sharedui.generated.resources.library__add_to_playing
import gamerlogue.sharedui.generated.resources.library__edit_review
import gamerlogue.sharedui.generated.resources.library__remove_from_backlog
import gamerlogue.sharedui.generated.resources.library__remove_from_collection
import gamerlogue.sharedui.generated.resources.library__remove_from_playing
import gamerlogue.sharedui.generated.resources.library__write_review
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.ui.views.library.components.AddToLibrarySheetViewModel
import org.jetbrains.compose.resources.StringResource

/** Label of the backlog toggle: removing when [current] is the backlog, adding otherwise. */
internal fun backlogToggleText(current: GameLibraryStatus?): StringResource =
    if (current == GameLibraryStatus.BACKLOG) Res.string.library__remove_from_backlog else Res.string.library__add_to_backlog

/** Label of the playing toggle: removing when [current] is playing, adding otherwise. */
internal fun playingToggleText(current: GameLibraryStatus?): StringResource =
    if (current == GameLibraryStatus.PLAYING) Res.string.library__remove_from_playing else Res.string.library__add_to_playing

/** Label of the collection toggle: removing when [current] is the collection, adding otherwise. */
internal fun collectionToggleText(current: GameLibraryStatus?): StringResource =
    if (current == GameLibraryStatus.OWNED) Res.string.library__remove_from_collection else Res.string.library__add_to_collection

/** Label of the review action: editing when the entry [hasReview], writing otherwise. */
internal fun reviewText(hasReview: Boolean): StringResource =
    if (hasReview) Res.string.library__edit_review else Res.string.library__write_review

/** The backlog toggle only adds a game not in the library yet or in the collection, or removes it from the backlog. */
internal fun canToggleBacklog(current: GameLibraryStatus?): Boolean =
    current == null || current == GameLibraryStatus.BACKLOG || current == GameLibraryStatus.OWNED

/** Like [canToggleBacklog], but an unreleased game cannot be owned. */
internal fun canToggleCollection(current: GameLibraryStatus?, released: Boolean): Boolean =
    (released && canToggleBacklog(current)) || current == GameLibraryStatus.OWNED

/**
 * A released game can be started or resumed; a finished one goes through the editor, since playing it again
 * clears its rating and review.
 */
internal fun canTogglePlaying(current: GameLibraryStatus?, released: Boolean): Boolean =
    (released && (canToggleBacklog(current) || current == GameLibraryStatus.PAUSED)) || current == GameLibraryStatus.PLAYING

/** Any released game not completed yet: completing keeps everything the entry holds. */
internal fun canComplete(current: GameLibraryStatus?, released: Boolean): Boolean =
    released && current != GameLibraryStatus.COMPLETED

/** Only a finished game is reviewed: the entry editor clears the review with any other status. */
internal fun canReview(current: GameLibraryStatus?): Boolean =
    current != null && current !in AddToLibrarySheetViewModel.UNRATED_STATUSES
