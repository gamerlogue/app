package it.maicol07.gamerlogue.data

import it.maicol07.spraypaintkt_annotation.Attr
import it.maicol07.spraypaintkt_annotation.Relation
import it.maicol07.spraypaintkt_annotation.ResourceSchema

/**
 * A custom game list. The wire type is `List`, but the schema is named `UserList`: a generated
 * `List` class in this package would shadow `kotlin.collections.List` for every schema here.
 */
@ResourceSchema(endpoint = "lists", resourceType = "List")
interface UserListSchema {
    @Attr val name: String
    @Attr val description: String?
    @Attr val visibility: String
        get() = UserSchema.VISIBILITY_PUBLIC
    @Attr val isRanked: Boolean
        get() = false
    @Attr val userId: String?
    @Attr val itemsCount: Int
        get() = 0
    @Attr val likesCount: Int
        get() = 0
    @Attr val commentsCount: Int
        get() = 0
    @Attr val likedByMe: Boolean
        get() = false

    /** Null for a plain list; the tiers of a tier list, best first, as JSON objects: read [tierList]. */
    @Attr val tiers: Any?
    @Attr val createdAt: String?
    @Attr val updatedAt: String?
    @Relation val user: UserSchema?

    val isPrivate: Boolean
        get() = visibility == UserSchema.VISIBILITY_PRIVATE

    /** [tiers] narrowed defensively: a tier in any other shape is left out. */
    val tierList: List<ListTier>
        get() = (tiers as? List<*>).orEmpty().mapNotNull { tier ->
            val map = tier as? Map<*, *> ?: return@mapNotNull null
            ListTier(map["id"] as? String ?: return@mapNotNull null, (map["label"] as? String).orEmpty(), (map["color"] as? String).orEmpty())
        }

    companion object {
        const val MAX_NAME_LENGTH = 100
        const val MAX_DESCRIPTION_LENGTH = 5000
    }
}

/** A game in a [UserListSchema]; it does not have to be in the owner's library. */
@ResourceSchema(endpoint = "list_items", resourceType = "ListItem")
interface UserListItemSchema {
    @Attr val listId: Int
    @Attr val gameId: Int

    /** Zero-based; left unset on creation, the server puts the game last. */
    @Attr val position: Int

    /** The [ListTier.id] holding the game in a tier list, null when unranked; set only by the reorder. */
    @Attr val tier: String?
    @Attr val note: String?
    @Attr val createdAt: String?
    @Attr val updatedAt: String?

    companion object {
        const val MAX_NOTE_LENGTH = 2000
    }
}

/** A tier of a tier list; [color] is `#RRGGBB`. */
data class ListTier(val id: String, val label: String, val color: String) {
    fun toAttribute(): Map<String, String> = mapOf("id" to id, "label" to label, "color" to color)

    companion object {
        const val MAX_TIERS = 10
        const val MAX_LABEL_LENGTH = 30

        /** One per position, red to blue like the classic tier charts; repeats past the last. */
        private val Colors = listOf("#FF7F7F", "#FFBF7F", "#FFDF7F", "#FFFF7F", "#BFFF7F", "#7FFF7F", "#7FFFFF", "#7FBFFF", "#7F7FFF", "#BF7FBF")

        /** The tier for [index] in a list of tiers, with its color from the palette. */
        fun at(index: Int, id: String, label: String) = ListTier(id, label, Colors[index % Colors.size])

        /** S, A, B, C and D. */
        fun defaults(): List<ListTier> = listOf("S", "A", "B", "C", "D").mapIndexed { index, label -> at(index, label.lowercase(), label) }
    }
}
