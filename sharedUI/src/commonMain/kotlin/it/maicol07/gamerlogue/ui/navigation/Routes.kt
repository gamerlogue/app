package it.maicol07.gamerlogue.ui.navigation

import androidx.navigation3.runtime.NavKey
import io.ktor.http.decodeURLPart
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTreeLayout
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * A destination's fixed place among the app's addresses, the same however the user got there: [pattern] spells its
 * path, `{field}` standing for a key argument; the other arguments become query parameters, but [hints] (arguments
 * only drawn while the screen loads) are left out and read back as null.
 */
private class Route(pattern: String, val hints: Set<String> = emptySet()) {
    val segments = pattern.split('/').filter(String::isNotEmpty)

    /** The arguments [path] gives this route, or null when it is not this route's. */
    fun match(path: List<String>): Map<String, String>? {
        if (path.size != segments.size) return null
        val captured = mutableMapOf<String, String>()
        segments.zip(path).forEach { (segment, value) ->
            val field = segment.field()
            when {
                field != null -> captured[field] = value
                segment != value -> return null
            }
        }
        return captured
    }
}

private fun String.field(): String? = removeSurrounding("{", "}").takeIf { it != this }

/**
 * Keyed by the generated key's class name. Settings screens sit under /settings, a game's reviews under its page; a
 * key missing here lives at its kebab-cased name, with every argument as a query parameter.
 */
private val routes = mapOf(
    "Discover" to Route(""),
    "Library" to Route("library"),
    "Calendar" to Route("calendar"),
    "Profile" to Route("profile"),
    "Login" to Route("login"),
    "GameDetail" to Route("game/{gameId}", hints = setOf("coverImageId", "gameName")),
    "GameReviews" to Route("game/{gameId}/reviews"),
    "GameList" to Route("games"),
    "EventList" to Route("events"),
    "UserProfile" to Route("user/{userId}"),
    "UserConnections" to Route("user/{userId}/{kind}"),
    "Wrapped" to Route("user/{userId}/wrapped/{year}"),
    "UserListDetail" to Route("list/{listId}"),
    "ReviewDetail" to Route("review/{entryId}"),
    "ReviewEditor" to Route("review/{entryId}/edit"),
    "Notifications" to Route("notifications"),
    "ActivityFeed" to Route("activity"),
    "Settings" to Route("settings"),
    "Appearance" to Route("settings/appearance"),
    "NotificationSettings" to Route("settings/notifications"),
    "ServerSettings" to Route("settings/server"),
    "UpdateSettings" to Route("settings/updates"),
    "Changelog" to Route("settings/updates/changelog"),
    "Backup" to Route("settings/backup"),
    "AiSettings" to Route("settings/ai"),
    "LinkedServices" to Route("settings/linked-services"),
    "SyncSettings" to Route("settings/sync"),
    "SyncHistory" to Route("settings/linked-services/history"),
    "SyncMatches" to Route("settings/linked-services/{service}/matches"),
    "BlockedUsers" to Route("settings/blocked-users"),
)

// Screens that act as they open (a service sync, an import applied) or hold what only the session has (a handed-off
// import, shared text): reopened from an address, they would repeat the action or find nothing.
private val unaddressable = setOf("SharedLink", "ServiceSync", "LibraryImportPreview")

private const val TYPE_KEY = "type"

private val navKeys = SerializersModule {
    polymorphic(NavKey::class) { with(RootNavTreeLayout) { polymorphicSerializationSubClasses() } }
}

private val json = Json {
    serializersModule = navKeys
    explicitNulls = false
}

// Every generated key is nested in RootNavTree: the serial names share its prefix.
private val keyNamePrefix = RootNavTree.Discover.serializer().descriptor.serialName.substringBeforeLast('.') + "."

/**
 * The address path of [this] (`/game/1942`, `/settings/appearance`, `/games?library-status=backlog`): lowercase,
 * enum arguments included. Null for a screen no address may reopen.
 */
fun NavKey.toPath(): String? {
    val fields = json.encodeToJsonElement(PolymorphicSerializer(NavKey::class), this).jsonObject
    val name = fields.getValue(TYPE_KEY).jsonPrimitive.content.removePrefix(keyNamePrefix)
    if (name in unaddressable) return null
    val descriptor = navKeys.getPolymorphic(NavKey::class, this)?.descriptor ?: return null
    val route = routes[name] ?: Route(name.toKebabCase())
    val values = (fields - TYPE_KEY - route.hints)
        .mapValues { (field, value) -> value.toText(descriptor.kindOf(field)) }
        .toMutableMap()
    val segments = route.segments.map { segment ->
        segment.field()?.let { values.remove(it)?.encodeURLPathPart() ?: return null } ?: segment
    }
    val query = values.entries.joinToString("&") { (field, value) ->
        field.toKebabCase().encodeURLParameter() + "=" + value.encodeURLParameter()
    }
    return segments.joinToString("/", prefix = "/") + if (query.isEmpty()) "" else "?$query"
}

/** The key an address [path] (with its query, as [toPath] spells it) names; null when it names none. */
fun navKeyOfPath(path: String): NavKey? {
    val segments = path.substringBefore('?').split('/').filter(String::isNotEmpty).map { it.decodeURLPart() }
    val parameters = path.substringAfter('?', "").split('&').filter(String::isNotEmpty).associate {
        it.substringBefore('=').decodeURLQueryComponent().toCamelCase() to
            it.substringAfter('=', "").decodeURLQueryComponent()
    }
    val fallback = segments.singleOrNull()?.toCamelCase()?.replaceFirstChar(Char::uppercaseChar)
        ?.takeIf { it !in routes }
        ?.let { it to Route(it.toKebabCase()) }
    return (routes.toList() + listOfNotNull(fallback)).firstNotNullOfOrNull { (name, route) ->
        // A path argument wins over a query parameter of the same name.
        route.match(segments)?.let { navKeyOf(name, parameters + it) }
    }
}

private fun navKeyOf(name: String, values: Map<String, String>): NavKey? {
    if (name in unaddressable) return null
    val deserializer = navKeys.getPolymorphic(NavKey::class, keyNamePrefix + name) ?: return null
    val descriptor = deserializer.descriptor
    return try {
        // Parameters the key has no field for (a tracking tag) are ignored.
        val fields = values.filterKeys { descriptor.getElementIndex(it) != CompositeDecoder.UNKNOWN_NAME }
            .mapValues { (field, text) -> text.toJson(descriptor.elementOf(field)) ?: return null }
        json.decodeFromJsonElement(deserializer, JsonObject(fields))
    } catch (_: SerializationException) {
        null
    }
}

private fun SerialDescriptor.elementOf(field: String) = getElementDescriptor(getElementIndex(field))

private fun SerialDescriptor.kindOf(field: String) = elementOf(field).kind

private fun JsonElement.toText(kind: SerialKind): String = when {
    this is JsonPrimitive && isString && kind == SerialKind.ENUM -> content.lowercase().replace('_', '-')
    this is JsonPrimitive && isString -> content
    else -> toString()
}

/** [this] as the JSON of a field of [descriptor]'s type; null for an enum value it does not have. */
private fun String.toJson(descriptor: SerialDescriptor): JsonElement? = when (descriptor.kind) {
    PrimitiveKind.STRING -> JsonPrimitive(this)
    SerialKind.ENUM -> descriptor.elementNames.firstOrNull { it.lowercase().replace('_', '-') == this }
        ?.let(::JsonPrimitive)
    else -> json.parseToJsonElement(this)
}

private val wordStart = Regex("(?<=[a-z0-9])(?=[A-Z])")

private fun String.toKebabCase() = replace(wordStart, "-").lowercase()

private fun String.toCamelCase() = split('-').let { words ->
    words.first() + words.drop(1).joinToString("") { word -> word.replaceFirstChar(Char::uppercaseChar) }
}
